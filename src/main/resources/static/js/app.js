/**
 * Smart Enterprise Procurement & PO Management - Interactive Prototype
 */

const API_BASE = '/api/v1';

// State Store
let state = {
  currentTab: 'requisitions',
  requisitions: [],
  purchaseOrders: [],
  readyRequisitions: [],
  suppliers: [],
  departments: [],
  categories: [],
  metrics: null,
  activeRequisitionId: null,
  activePurchaseOrderId: null
};

async function apiFetch(url, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const headers = { ...(options.headers || {}) };

  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    const csrfResponse = await fetch('/auth/csrf', { credentials: 'same-origin' });
    if (!csrfResponse.ok) throw new Error('Could not retrieve request security token');
    const csrf = await csrfResponse.json();
    headers[csrf.headerName] = csrf.token;
  }

  return fetch(url, { ...options, credentials: 'same-origin', headers });
}

// DOM Content Loaded
document.addEventListener('DOMContentLoaded', () => {
  initTabs();
  initModals();
  initLogout();
  initHelpAssistant();
  refreshAllData();
});

function initLogout() {
  const logoutButton = document.getElementById('logout-button');
  if (!logoutButton) return;

  logoutButton.addEventListener('click', async () => {
    logoutButton.disabled = true;
    try {
      const csrfResponse = await fetch('/auth/csrf');
      if (!csrfResponse.ok) throw new Error('Could not retrieve sign-out token');
      const csrf = await csrfResponse.json();
      const response = await fetch('/logout', {
        method: 'POST',
        headers: { [csrf.headerName]: csrf.token }
      });
      if (!response.ok) throw new Error('Sign-out request was rejected');
      window.location.assign(response.url || '/login?logout');
    } catch (error) {
      console.error('Error signing out:', error);
      logoutButton.disabled = false;
      showToast('Could not sign out. Please try again.', 'error');
    }
  });
}

// Tab Navigation
function initTabs() {
  const tabs = document.querySelectorAll('.nav-tab');
  tabs.forEach(tab => {
    tab.addEventListener('click', () => {
      tabs.forEach(t => t.classList.remove('active'));
      tab.classList.add('active');

      const targetId = tab.getAttribute('data-tab');
      document.querySelectorAll('.tab-content').forEach(tc => tc.classList.remove('active'));
      const targetPanel = document.getElementById(targetId);
      if (targetPanel) {
        targetPanel.classList.add('active');
        state.currentTab = targetId;
      }
    });
  });
}

// Refresh all live data
async function refreshAllData() {
  await Promise.all([
    fetchMetrics(),
    fetchRequisitions(),
    fetchPurchaseOrders(),
    fetchMasterData()
  ]);
}

// 1. Fetch Procurement Metrics
async function fetchMetrics() {
  try {
    const res = await apiFetch(`${API_BASE}/purchase-orders/metrics`);
    const json = await res.json();
    if (json.success && json.data) {
      state.metrics = json.data;
      renderMetrics(json.data);
    }
  } catch (err) {
    console.error('Error fetching metrics:', err);
  }
}

function renderMetrics(data) {
  const formatCurrency = (val) => '₹' + Number(val || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });

  document.getElementById('metric-total-spend').textContent = formatCurrency(data.totalCommittedSpend);
  document.getElementById('metric-active-orders').textContent = data.activeOrdersCount || 0;
  document.getElementById('metric-delivered-orders').textContent = data.deliveredOrdersCount || 0;
  document.getElementById('metric-overdue-orders').textContent = data.overdueOrdersCount || 0;
  document.getElementById('metric-avg-fulfillment').textContent = (data.overallFulfillmentPercentage || 0) + '%';
}

// 2. Fetch Requisitions
async function fetchRequisitions(statusFilter = '') {
  try {
    const url = statusFilter
      ? `${API_BASE}/requisitions?status=${statusFilter}&size=50`
      : `${API_BASE}/requisitions?size=50`;
    const res = await apiFetch(url);
    const json = await res.json();
    if (json.success && json.data) {
      state.requisitions = json.data.content || [];
      renderRequisitionsTable(state.requisitions);
    }
  } catch (err) {
    console.error('Error fetching requisitions:', err);
  }
}

function renderRequisitionsTable(list) {
  const tbody = document.getElementById('requisitions-table-body');
  if (!tbody) return;

  if (!list.length) {
    tbody.innerHTML = `<tr><td colspan="7" style="text-align:center; color: var(--text-muted); padding: 2rem;">No purchase requisitions found.</td></tr>`;
    return;
  }

  tbody.innerHTML = list.map(req => {
    const formatCurrency = '₹' + Number(req.totalEstimatedAmount || 0).toLocaleString('en-IN');
    const itemsCount = (req.items && req.items.length) || 0;
    const canSubmit = req.status === 'DRAFT' || req.status === 'REVISION_REQUIRED';
    const isPending = req.status === 'PENDING_APPROVAL';
    const isApproved = req.status === 'APPROVED';

    return `
      <tr>
        <td>
          <strong style="color: var(--primary); font-family: monospace;">${req.requisitionNumber}</strong>
          <div style="font-size: 0.75rem; color: var(--text-dim);">${req.title}</div>
        </td>
        <td>
          <div>${req.departmentName || '—'}</div>
          <span style="font-size: 0.74rem; color: var(--text-muted);">${req.departmentCode || ''}</span>
        </td>
        <td>
          <div>${req.supplierName || '<span style="color:var(--text-dim)">Undesignated</span>'}</div>
          <span style="font-size: 0.74rem; color: var(--text-muted);">${req.categoryName || ''}</span>
        </td>
        <td>
          <strong>${formatCurrency}</strong>
          <div style="font-size: 0.72rem; color: var(--text-dim);">${itemsCount} item(s)</div>
        </td>
        <td>
          <span class="status-chip status-${req.status}">${req.status.replace(/_/g, ' ')}</span>
        </td>
        <td>
          <div style="font-size: 0.8rem;">${req.requesterName}</div>
          <div style="font-size: 0.72rem; color: var(--text-dim);">${req.requesterEmail}</div>
        </td>
        <td>
          <div style="display: flex; gap: 0.4rem; align-items: center;">
            <button class="btn btn-secondary btn-sm" onclick="viewWorkflowProgress(${req.id})">
              Workflow
            </button>
            ${canSubmit ? `
              <button class="btn btn-primary btn-sm" onclick="submitRequisition(${req.id})">
                Submit
              </button>
            ` : ''}
            ${isApproved && !req.associatedPoNumber ? `
              <button class="btn btn-success btn-sm" onclick="openGeneratePoModalWithReq(${req.id})">
                + PO
              </button>
            ` : ''}
          </div>
        </td>
      </tr>
    `;
  }).join('');
}

// 3. Workflow Progress Modal & Approval Actions
async function viewWorkflowProgress(reqId) {
  state.activeRequisitionId = reqId;
  try {
    const res = await apiFetch(`${API_BASE}/requisitions/${reqId}/workflow-progress`);
    const json = await res.json();
    if (!json.success || !json.data) {
      showToast('Could not load workflow details', 'error');
      return;
    }

    const data = json.data;
    document.getElementById('wf-pr-number').textContent = data.requisitionNumber;
    document.getElementById('wf-title').textContent = data.title;
    document.getElementById('wf-amount').textContent = '₹' + Number(data.totalEstimatedAmount || 0).toLocaleString('en-IN');
    document.getElementById('wf-status-badge').className = `status-chip status-${data.status}`;
    document.getElementById('wf-status-badge').textContent = data.status.replace(/_/g, ' ');
    document.getElementById('wf-message').textContent = data.workflowMessage;

    // Progress Bar
    document.getElementById('wf-progress-text').textContent = `${data.progressPercentage}% Complete (${data.completedTiers}/${data.totalApprovalTiers} Tiers)`;
    document.getElementById('wf-progress-bar').style.width = `${data.progressPercentage}%`;

    // Stepper Timeline
    const stepsContainer = document.getElementById('wf-stepper-steps');
    if (!data.approvalSteps || data.approvalSteps.length === 0) {
      stepsContainer.innerHTML = `<div style="color: var(--text-muted); font-size: 0.85rem; padding: 1rem;">No approval steps generated yet. Submit requisition to initiate workflow routing.</div>`;
    } else {
      stepsContainer.innerHTML = data.approvalSteps.map(step => {
        const stepClass = step.stepStatus.toLowerCase();
        return `
          <div class="step-item ${stepClass}">
            <div class="step-dot">${step.approvalTier}</div>
            <div class="step-content">
              <div class="step-header">
                <span class="step-role">${step.approverRole}</span>
                <span class="status-chip status-${step.stepStatus}">${step.stepStatus}</span>
              </div>
              <div class="step-email">${step.approverEmail}</div>
              ${step.actionComments ? `<div style="font-size: 0.78rem; color: #cbd5e1; margin-top: 0.35rem; font-style: italic;">"${step.actionComments}"</div>` : ''}
              ${step.actionTimestamp ? `<div style="font-size: 0.7rem; color: var(--text-dim); margin-top: 0.2rem;">${new Date(step.actionTimestamp).toLocaleString()}</div>` : ''}
            </div>
          </div>
        `;
      }).join('');
    }

    // Approver Action Card visibility
    const actionCard = document.getElementById('wf-action-card');
    if (data.status === 'PENDING_APPROVAL' && data.currentPendingApproverEmail) {
      actionCard.style.display = 'block';
      document.getElementById('wf-action-approver-email').value = data.currentPendingApproverEmail;
      document.getElementById('wf-action-approver-hint').textContent = `Required approver: ${data.currentPendingApproverRole} (${data.currentPendingApproverEmail})`;
    } else {
      actionCard.style.display = 'none';
    }

    // Open Modal
    openModal('workflow-modal');
  } catch (err) {
    console.error('Error opening workflow modal:', err);
    showToast('Failed to load workflow data', 'error');
  }
}

// Submit Requisition
async function submitRequisition(id) {
  try {
    const res = await apiFetch(`${API_BASE}/requisitions/${id}/submit`, { method: 'POST' });
    const json = await res.json();
    if (json.success) {
      showToast('Requisition submitted into workflow engine!', 'success');
      refreshAllData();
      viewWorkflowProgress(id);
    } else {
      showToast(json.message || 'Failed to submit requisition', 'error');
    }
  } catch (err) {
    showToast('Server connection error', 'error');
  }
}

// Execute Approval Action (APPROVE / REJECT / REQUEST_REVISION)
async function executeApprovalAction(actionType) {
  if (!state.activeRequisitionId) return;

  const email = document.getElementById('wf-action-approver-email').value.trim();
  const comments = document.getElementById('wf-action-comments').value.trim();

  if (!email) {
    showToast('Approver email is required', 'error');
    return;
  }

  try {
    const res = await apiFetch(`${API_BASE}/requisitions/${state.activeRequisitionId}/approval`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        action: actionType,
        approverEmail: email,
        comments: comments || `${actionType} processed via Enterprise Procurement Portal`
      })
    });

    const json = await res.json();
    if (json.success) {
      showToast(`Action ${actionType} recorded successfully!`, 'success');
      document.getElementById('wf-action-comments').value = '';
      refreshAllData();
      viewWorkflowProgress(state.activeRequisitionId);
    } else {
      showToast(json.message || `Approval action failed`, 'error');
    }
  } catch (err) {
    showToast('Server communication error', 'error');
  }
}

// 4. Fetch Purchase Orders
async function fetchPurchaseOrders(statusFilter = '') {
  try {
    const url = statusFilter
      ? `${API_BASE}/purchase-orders?status=${statusFilter}&size=50`
      : `${API_BASE}/purchase-orders?size=50`;
    const res = await apiFetch(url);
    const json = await res.json();
    if (json.success && json.data) {
      state.purchaseOrders = json.data.content || [];
      renderPurchaseOrdersTable(state.purchaseOrders);
    }
  } catch (err) {
    console.error('Error fetching POs:', err);
  }
}

function renderPurchaseOrdersTable(list) {
  const tbody = document.getElementById('orders-table-body');
  if (!tbody) return;

  if (!list.length) {
    tbody.innerHTML = `<tr><td colspan="7" style="text-align:center; color: var(--text-muted); padding: 2rem;">No purchase orders found.</td></tr>`;
    return;
  }

  tbody.innerHTML = list.map(po => {
    const formatCurrency = '₹' + Number(po.totalAmount || 0).toLocaleString('en-IN');
    const isDraft = po.status === 'DRAFT';
    const isIssued = po.status === 'ISSUED';
    const canReceive = po.status === 'ISSUED' || po.status === 'CONFIRMED' || po.status === 'PARTIALLY_DELIVERED';
    const isDelivered = po.status === 'DELIVERED';

    return `
      <tr>
        <td>
          <strong style="color: var(--accent-cyan); font-family: monospace;">${po.orderNumber}</strong>
          <div style="font-size: 0.75rem; color: var(--text-dim);">${po.title}</div>
        </td>
        <td>
          <div>${po.supplierName}</div>
          <span style="font-size: 0.74rem; color: var(--text-muted);">${po.supplierCode || ''}</span>
        </td>
        <td>
          <div>${po.departmentName}</div>
          <span style="font-size: 0.74rem; color: var(--text-muted);">${po.paymentTerms || 'Net 30'}</span>
        </td>
        <td>
          <strong>${formatCurrency}</strong>
          <div style="font-size: 0.72rem; color: var(--text-dim);">Tax: ₹${po.taxAmount || 0} (18%)</div>
        </td>
        <td>
          <span class="status-chip status-${po.status}">${po.status.replace(/_/g, ' ')}</span>
        </td>
        <td style="min-width: 140px;">
          <div style="display: flex; justify-content: space-between; font-size: 0.75rem; margin-bottom: 2px;">
            <span>${po.fulfillmentPercentage || 0}%</span>
            <span>${po.totalReceivedQuantity || 0}/${po.totalOrderedQuantity || 0} units</span>
          </div>
          <div class="progress-bar-container">
            <div class="progress-bar-fill" style="width: ${po.fulfillmentPercentage || 0}%;"></div>
          </div>
        </td>
        <td>
          <div style="display: flex; gap: 0.4rem; align-items: center;">
            <button class="btn btn-secondary btn-sm" onclick="viewFulfillmentSummary(${po.id})">
              Fulfillment
            </button>
            ${isDraft ? `
              <button class="btn btn-primary btn-sm" onclick="issuePurchaseOrder(${po.id})">
                Issue
              </button>
            ` : ''}
            ${isIssued ? `
              <button class="btn btn-warning btn-sm" onclick="confirmPurchaseOrder(${po.id})">
                Confirm
              </button>
            ` : ''}
            ${canReceive ? `
              <button class="btn btn-success btn-sm" onclick="openGoodsReceiptModal(${po.id})">
                + GRN
              </button>
            ` : ''}
            ${isDelivered ? `
              <button class="btn btn-primary btn-sm" onclick="closePurchaseOrder(${po.id})">
                Close
              </button>
            ` : ''}
          </div>
        </td>
      </tr>
    `;
  }).join('');
}

// 5. Fulfillment Summary Modal
async function viewFulfillmentSummary(poId) {
  state.activePurchaseOrderId = poId;
  try {
    const res = await apiFetch(`${API_BASE}/purchase-orders/${poId}/fulfillment-summary`);
    const json = await res.json();
    if (!json.success || !json.data) {
      showToast('Could not load fulfillment summary', 'error');
      return;
    }

    const data = json.data;
    document.getElementById('fs-po-number').textContent = data.orderNumber;
    document.getElementById('fs-title').textContent = data.title;
    document.getElementById('fs-supplier').textContent = `${data.supplierName} (${data.supplierCode})`;
    document.getElementById('fs-status-badge').className = `status-chip status-${data.status}`;
    document.getElementById('fs-status-badge').textContent = data.status.replace(/_/g, ' ');
    document.getElementById('fs-message').textContent = data.fulfillmentStatusMessage;

    // Progress Bar
    document.getElementById('fs-progress-text').textContent = `${data.fulfillmentPercentage}% Fulfilled (${data.totalReceivedQuantity}/${data.totalOrderedQuantity} Units)`;
    document.getElementById('fs-progress-bar').style.width = `${data.fulfillmentPercentage}%`;

    // Overdue Alert
    const overdueCard = document.getElementById('fs-overdue-alert');
    if (data.overdue) {
      overdueCard.style.display = 'block';
      document.getElementById('fs-overdue-days').textContent = data.daysOverdue;
    } else {
      overdueCard.style.display = 'none';
    }

    // Line Items Breakdown
    const lineItemsTbody = document.getElementById('fs-items-tbody');
    lineItemsTbody.innerHTML = (data.lineItems || []).map(item => `
      <tr>
        <td><strong>${item.itemDescription}</strong></td>
        <td>${item.orderedQuantity} ${item.unitOfMeasure || 'UNITS'}</td>
        <td style="color: var(--success); font-weight:700;">${item.receivedQuantity}</td>
        <td style="color: ${item.remainingQuantity > 0 ? 'var(--warning)' : 'var(--text-muted)'}; font-weight:700;">${item.remainingQuantity}</td>
        <td>
          <span class="status-chip ${item.fullyReceived ? 'status-APPROVED' : 'status-PENDING_APPROVAL'}">
            ${item.fullyReceived ? 'FULFILLED' : 'PENDING'}
          </span>
        </td>
      </tr>
    `).join('');

    // Goods Receipts History
    const grnList = document.getElementById('fs-grn-list');
    if (!data.goodsReceiptHistory || data.goodsReceiptHistory.length === 0) {
      grnList.innerHTML = `<div style="color: var(--text-muted); font-size: 0.85rem;">No goods receipt notes recorded yet.</div>`;
    } else {
      grnList.innerHTML = data.goodsReceiptHistory.map(grn => `
        <div style="background: rgba(255,255,255,0.03); border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 0.75rem 1rem; margin-bottom: 0.6rem;">
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.25rem;">
            <strong style="color: var(--accent-cyan); font-family: monospace;">${grn.receiptNumber}</strong>
            <span style="font-size: 0.75rem; color: var(--text-dim);">${grn.receivedDate}</span>
          </div>
          <div style="font-size: 0.8rem; color: var(--text-muted);">
            Delivery Note: ${grn.deliveryNoteNumber || '—'} | Carrier: ${grn.carrierName || '—'} | Inspector: ${grn.receivedBy}
          </div>
          ${grn.inspectionRemarks ? `<div style="font-size: 0.75rem; color: #cbd5e1; margin-top: 0.25rem; font-style: italic;">"${grn.inspectionRemarks}"</div>` : ''}
        </div>
      `).join('');
    }

    openModal('fulfillment-modal');
  } catch (err) {
    console.error('Error opening fulfillment summary:', err);
    showToast('Failed to load fulfillment data', 'error');
  }
}

// 6. PO Actions: Issue, Confirm, Close
async function issuePurchaseOrder(poId) {
  try {
    const res = await apiFetch(`${API_BASE}/purchase-orders/${poId}/issue?issuedBy=procurement.lead@enterprise.com`, { method: 'PATCH' });
    const json = await res.json();
    if (json.success) {
      showToast('Purchase Order issued to vendor!', 'success');
      refreshAllData();
    } else {
      showToast(json.message || 'Failed to issue PO', 'error');
    }
  } catch (err) {
    showToast('Server communication error', 'error');
  }
}

async function confirmPurchaseOrder(poId) {
  try {
    const res = await apiFetch(`${API_BASE}/purchase-orders/${poId}/confirm?confirmedBy=vendor.rep@apextech.com`, { method: 'PATCH' });
    const json = await res.json();
    if (json.success) {
      showToast('Vendor confirmed PO fulfillment commitment!', 'success');
      refreshAllData();
    } else {
      showToast(json.message || 'Failed to confirm PO', 'error');
    }
  } catch (err) {
    showToast('Server communication error', 'error');
  }
}

async function closePurchaseOrder(poId) {
  try {
    const res = await apiFetch(`${API_BASE}/purchase-orders/${poId}/close?closedBy=procurement.manager@enterprise.com&remarks=Full delivery verified and matched.`, { method: 'PATCH' });
    const json = await res.json();
    if (json.success) {
      showToast('Purchase Order closed successfully!', 'success');
      refreshAllData();
    } else {
      showToast(json.message || 'Failed to close PO', 'error');
    }
  } catch (err) {
    showToast('Server communication error', 'error');
  }
}

// 7. Record Goods Receipt Modal
function openGoodsReceiptModal(poId) {
  state.activePurchaseOrderId = poId;
  const po = state.purchaseOrders.find(p => p.id === poId);
  if (!po) return;

  document.getElementById('grn-po-number').textContent = po.orderNumber;
  document.getElementById('grn-supplier').textContent = po.supplierName;

  const itemsContainer = document.getElementById('grn-items-inputs');
  itemsContainer.innerHTML = (po.items || []).map(item => `
    <div style="background: rgba(255,255,255,0.02); border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 0.85rem; margin-bottom: 0.75rem;">
      <div style="font-weight: 700; font-size: 0.85rem; margin-bottom: 0.35rem;">${item.itemDescription}</div>
      <div style="font-size: 0.75rem; color: var(--text-dim); margin-bottom: 0.5rem;">
        Ordered: ${item.orderedQuantity} | Received So Far: ${item.receivedQuantity} | Remaining: <strong style="color: var(--warning);">${item.remainingQuantity}</strong>
      </div>
      <div class="form-row">
        <div class="form-group" style="margin-bottom:0;">
          <label style="font-size:0.7rem;">Quantity Received Now</label>
          <input type="number" class="form-control grn-qty-input" data-item-id="${item.id}" max="${item.remainingQuantity}" min="0" value="${item.remainingQuantity}">
        </div>
        <div class="form-group" style="margin-bottom:0;">
          <label style="font-size:0.7rem;">Rejected (If Damaged)</label>
          <input type="number" class="form-control grn-rejected-input" data-item-id="${item.id}" min="0" value="0">
        </div>
      </div>
    </div>
  `).join('');

  openModal('grn-modal');
}

async function submitGoodsReceipt() {
  if (!state.activePurchaseOrderId) return;

  const deliveryNote = document.getElementById('grn-delivery-note').value.trim();
  const carrier = document.getElementById('grn-carrier').value.trim();
  const receivedBy = document.getElementById('grn-received-by').value.trim();
  const remarks = document.getElementById('grn-remarks').value.trim();

  if (!receivedBy) {
    showToast('Receiver name/ID is required', 'error');
    return;
  }

  const itemInputs = document.querySelectorAll('.grn-qty-input');
  const itemsPayload = [];

  itemInputs.forEach(input => {
    const itemId = Number(input.getAttribute('data-item-id'));
    const qtyReceived = Number(input.value || 0);
    const rejInput = document.querySelector(`.grn-rejected-input[data-item-id="${itemId}"]`);
    const qtyRejected = Number(rejInput ? rejInput.value || 0 : 0);

    if (qtyReceived > 0 || qtyRejected > 0) {
      itemsPayload.push({
        orderItemId: itemId,
        quantityReceived: qtyReceived,
        quantityRejected: qtyRejected,
        remarks: 'Physical inspection completed at receiving dock'
      });
    }
  });

  if (!itemsPayload.length) {
    showToast('At least one item must have a quantity received', 'error');
    return;
  }

  try {
    const res = await apiFetch(`${API_BASE}/purchase-orders/${state.activePurchaseOrderId}/goods-receipts`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        deliveryNoteNumber: deliveryNote || 'DN-LIVE-RECEIPT',
        carrierName: carrier || 'Standard Freight',
        receivedBy: receivedBy,
        inspectionRemarks: remarks || 'Shipment received and verified',
        items: itemsPayload
      })
    });

    const json = await res.json();
    if (json.success) {
      showToast(`Goods Receipt ${json.data.receiptNumber} recorded!`, 'success');
      closeModal('grn-modal');
      refreshAllData();
      viewFulfillmentSummary(state.activePurchaseOrderId);
    } else {
      showToast(json.message || 'Failed to record goods receipt', 'error');
    }
  } catch (err) {
    showToast('Server communication error', 'error');
  }
}

// 8. Generate PO from Approved Requisition Modal
async function openGeneratePoModal() {
  try {
    const res = await apiFetch(`${API_BASE}/requisitions/ready-for-po`);
    const json = await res.json();
    const select = document.getElementById('gen-po-req-select');

    if (json.success && json.data && json.data.content) {
      state.readyRequisitions = json.data.content;
      if (!state.readyRequisitions.length) {
        select.innerHTML = `<option value="">No approved requisitions currently waiting for PO</option>`;
      } else {
        select.innerHTML = `<option value="">Select an Approved Requisition...</option>` +
          state.readyRequisitions.map(r => `
            <option value="${r.id}">[${r.requisitionNumber}] ${r.title} — ₹${r.totalEstimatedAmount.toLocaleString('en-IN')}</option>
          `).join('');
      }
    }
    openModal('generate-po-modal');
  } catch (err) {
    showToast('Failed to load ready requisitions', 'error');
  }
}

function openGeneratePoModalWithReq(reqId) {
  openGeneratePoModal().then(() => {
    const select = document.getElementById('gen-po-req-select');
    if (select) select.value = reqId;
  });
}

async function submitGeneratePo() {
  const reqId = document.getElementById('gen-po-req-select').value;
  if (!reqId) {
    showToast('Please select a requisition', 'error');
    return;
  }

  const deliveryDate = document.getElementById('gen-po-delivery-date').value;
  const address = document.getElementById('gen-po-address').value.trim();
  const paymentTerms = document.getElementById('gen-po-terms').value.trim();

  try {
    const res = await apiFetch(`${API_BASE}/purchase-orders/generate-from-requisition?createdBy=procurement.lead@enterprise.com`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        requisitionId: Number(reqId),
        expectedDeliveryDate: deliveryDate || null,
        deliveryAddress: address || 'Central Warehouse Bay 4',
        paymentTerms: paymentTerms || 'Net 30 Days'
      })
    });

    const json = await res.json();
    if (json.success) {
      showToast(`Purchase Order ${json.data.orderNumber} successfully created!`, 'success');
      closeModal('generate-po-modal');
      refreshAllData();
      // Switch to PO tab
      document.querySelector('[data-tab="orders"]').click();
    } else {
      showToast(json.message || 'Failed to generate PO', 'error');
    }
  } catch (err) {
    showToast('Server communication error', 'error');
  }
}

// 9. Create New Requisition Modal
function openCreateRequisitionModal() {
  // Populate dropdowns
  const deptSelect = document.getElementById('new-req-department');
  deptSelect.innerHTML = state.departments.map(d => `<option value="${d.id}">${d.name} (${d.deptCode})</option>`).join('');

  const catSelect = document.getElementById('new-req-category');
  catSelect.innerHTML = state.categories.map(c => `<option value="${c.id}">${c.name} (${c.categoryCode})</option>`).join('');

  const supSelect = document.getElementById('new-req-supplier');
  supSelect.innerHTML = `<option value="">(Optional) No designated vendor</option>` +
    state.suppliers.map(s => `<option value="${s.id}">${s.legalName} (${s.supplierCode}) - ${s.status}</option>`).join('');

  openModal('new-requisition-modal');
}

async function submitNewRequisition() {
  const title = document.getElementById('new-req-title').value.trim();
  const description = document.getElementById('new-req-desc').value.trim();
  const departmentId = Number(document.getElementById('new-req-department').value);
  const categoryId = Number(document.getElementById('new-req-category').value);
  const supplierVal = document.getElementById('new-req-supplier').value;
  const supplierId = supplierVal ? Number(supplierVal) : null;
  const requesterName = document.getElementById('new-req-user').value.trim();
  const requesterEmail = document.getElementById('new-req-email').value.trim();
  const priority = document.getElementById('new-req-priority').value;

  const itemDesc = document.getElementById('new-req-item-desc').value.trim();
  const itemQty = Number(document.getElementById('new-req-item-qty').value || 1);
  const itemPrice = Number(document.getElementById('new-req-item-price').value || 0);

  if (!title || !requesterName || !requesterEmail || !itemDesc || itemPrice <= 0) {
    showToast('Please fill all required fields and valid item pricing', 'error');
    return;
  }

  try {
    const res = await apiFetch(`${API_BASE}/requisitions`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        title,
        description,
        departmentId,
        categoryId,
        supplierId,
        requesterName,
        requesterEmail,
        priority,
        items: [
          {
            itemDescription: itemDesc,
            quantity: itemQty,
            unitPrice: itemPrice,
            unitOfMeasure: 'UNITS'
          }
        ]
      })
    });

    const json = await res.json();
    if (json.success) {
      showToast(`Requisition ${json.data.requisitionNumber} created in DRAFT status!`, 'success');
      closeModal('new-requisition-modal');
      refreshAllData();
      viewWorkflowProgress(json.data.id);
    } else {
      showToast(json.message || 'Creation failed', 'error');
    }
  } catch (err) {
    showToast('Server communication error', 'error');
  }
}

// 10. Master Data Fetch
async function fetchMasterData() {
  try {
    const [supRes, deptRes, catRes, apprRes] = await Promise.all([
      apiFetch(`${API_BASE}/suppliers?size=50`).then(r => r.json()),
      apiFetch(`${API_BASE}/departments?size=50`).then(r => r.json()),
      apiFetch(`${API_BASE}/categories?size=50`).then(r => r.json()),
      apiFetch(`${API_BASE}/approval-hierarchies?size=50`).then(r => r.json())
    ]);

    if (supRes.success && supRes.data) state.suppliers = supRes.data.content || [];
    if (deptRes.success && deptRes.data) state.departments = deptRes.data.content || [];
    if (catRes.success && catRes.data) state.categories = catRes.data.content || [];

    renderMasterData(state.suppliers, state.departments, apprRes.data ? apprRes.data.content : []);
  } catch (err) {
    console.error('Error fetching master data:', err);
  }
}

function renderMasterData(suppliers, departments, rules) {
  const supTbody = document.getElementById('suppliers-table-body');
  if (supTbody) {
    supTbody.innerHTML = suppliers.map(s => `
      <tr>
        <td><strong>${s.supplierCode}</strong></td>
        <td>${s.legalName}</td>
        <td>${s.taxId || '—'}</td>
        <td><span class="status-chip status-${s.status}">${s.status}</span></td>
        <td>${s.riskTier || 'LOW'}</td>
        <td>${s.email}</td>
      </tr>
    `).join('');
  }

  const apprTbody = document.getElementById('approval-rules-tbody');
  if (apprTbody) {
    apprTbody.innerHTML = rules.map(r => `
      <tr>
        <td><strong>Tier ${r.approvalTier}</strong></td>
        <td>${r.approverRole}</td>
        <td>${r.approverEmail}</td>
        <td>${r.departmentName || '<span style="color:var(--text-dim)">Global</span>'}</td>
        <td>₹${Number(r.minThresholdAmount).toLocaleString('en-IN')} – ${r.maxThresholdAmount ? '₹' + Number(r.maxThresholdAmount).toLocaleString('en-IN') : 'Unbounded'}</td>
      </tr>
    `).join('');
  }
}

// Modal System Helpers
function initModals() {
  document.querySelectorAll('.modal-close, [data-close-modal]').forEach(btn => {
    btn.addEventListener('click', (e) => {
      const modal = e.target.closest('.modal-overlay');
      if (modal) modal.classList.remove('active');
    });
  });

  window.addEventListener('click', (e) => {
    if (e.target.classList.contains('modal-overlay')) {
      e.target.classList.remove('active');
    }
  });
}

function openModal(modalId) {
  const modal = document.getElementById(modalId);
  if (modal) modal.classList.add('active');
}

function closeModal(modalId) {
  const modal = document.getElementById(modalId);
  if (modal) modal.classList.remove('active');
}

// Toast Notifications
function showToast(message, type = 'info') {
  const container = document.getElementById('toast-container');
  if (!container) return;

  const toast = document.createElement('div');
  toast.className = `toast toast-${type}`;
  toast.innerHTML = `
    <span>${type === 'success' ? '✓' : type === 'error' ? '✕' : 'ℹ'}</span>
    <div style="font-size:0.86rem; font-weight:600;">${message}</div>
  `;

  container.appendChild(toast);
  setTimeout(() => {
    toast.style.opacity = '0';
    toast.style.transform = 'translateY(10px)';
    setTimeout(() => toast.remove(), 300);
  }, 3500);
}

function initHelpAssistant() {
  const toggle = document.getElementById('help-assistant-toggle');
  const panel = document.getElementById('help-assistant-panel');
  const close = document.getElementById('help-assistant-close');
  const form = document.getElementById('help-assistant-form');
  const input = document.getElementById('help-assistant-input');
  const messages = document.getElementById('help-assistant-messages');

  if (!toggle || !panel || !close || !form || !input || !messages) return;

  const setOpen = (open) => {
    panel.hidden = !open;
    toggle.setAttribute('aria-expanded', String(open));
    if (open) input.focus();
    else toggle.focus();
  };

  toggle.addEventListener('click', () => setOpen(panel.hidden));
  close.addEventListener('click', () => setOpen(false));
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && !panel.hidden) setOpen(false);
  });

  form.addEventListener('submit', (event) => {
    event.preventDefault();
    const question = input.value.trim();
    if (!question) return;

    addHelpAssistantMessage(messages, question, 'user');
    addHelpAssistantMessage(messages, getHelpAssistantAnswer(question), 'bot');
    input.value = '';
    input.focus();
  });

  document.querySelectorAll('[data-help-question]').forEach((button) => {
    button.addEventListener('click', () => {
      const question = button.dataset.helpQuestion;
      addHelpAssistantMessage(messages, question, 'user');
      addHelpAssistantMessage(messages, getHelpAssistantAnswer(question), 'bot');
      input.focus();
    });
  });
}

function addHelpAssistantMessage(container, text, sender) {
  const message = document.createElement('div');
  message.className = `help-assistant__message help-assistant__message--${sender}`;
  message.textContent = text;
  container.appendChild(message);
  container.scrollTop = container.scrollHeight;
}

function getHelpAssistantAnswer(question) {
  const normalized = question.toLowerCase();

  if (/\b(create|new|submit|submission)\b/.test(normalized) && /\b(requisition|request|pr)\b/.test(normalized)) {
    return 'Open Requisitions & Workflows, choose + New Requisition, add the request details and items, then save it as a draft. Use Submit on the requisition when it is ready to enter the approval workflow.';
  }
  if (
    (/\b(my|mine|i submitted|i created)\b/.test(normalized) && /\b(requisition|request|approval|purchase order|po|pr)\b/.test(normalized))
    || /\b(?:pr|po)-\d{4}-\d+\b/i.test(normalized)
  ) {
    return 'I can’t look up personal requisition, approval, or purchase-order records. In Requisitions & Workflows, find your request and choose Workflow to see its current step and history.';
  }
  if (/\b(approval|approver|approve|workflow)\b/.test(normalized)) {
    return 'Submitted requisitions are routed through the configured approval hierarchy. Open the request’s Workflow view to see its current approver, progress, and audit history. Approvers can review assigned work in their pending approvals inbox.';
  }
  if (/\b(goods receipt|grn|received|delivery note)\b/.test(normalized)) {
    return 'Open the purchase order and use its Goods Receipt action to record delivered quantities and inspection details. The order’s fulfillment summary shows received and remaining quantities.';
  }
  if (/\b(purchase order|po|delivery|fulfillment|fulfilment)\b/.test(normalized)) {
    return 'Open Purchase Orders & Fulfillment to find an order and view its fulfillment progress. The order details include delivery status; recorded Goods Receipt Notes update received quantities.';
  }
  if (/\b(supplier|vendor|category|department|master data)\b/.test(normalized)) {
    return 'Open Master Data & Rules to review supplier records, departments, categories, and approval rules.';
  }
  if (/\b(help|support|agent|human|contact|escalate)\b/.test(normalized)) {
    return 'No support contact or live-agent handoff is configured in Procflow. For help I can’t provide, contact your organization’s procurement support through its usual channel and include the relevant requisition or PO number.';
  }

  return 'I can help with requisition creation, approval workflows, purchase-order fulfillment, goods receipts, and master data. I can’t access personal records or perform actions. No live support handoff is configured.';
}
