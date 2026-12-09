document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('[data-password-toggle]').forEach(button => {
    const input = document.querySelector(button.dataset.passwordToggle);
    if (!input) return;

    button.addEventListener('click', () => {
      const revealPassword = input.type === 'password';
      input.type = revealPassword ? 'text' : 'password';
      button.textContent = revealPassword ? 'Hide' : 'Show';
      button.setAttribute('aria-label', revealPassword ? 'Hide password' : 'Show password');
      button.setAttribute('aria-pressed', String(revealPassword));
    });
  });

  const form = document.getElementById('registration-form');
  if (!form) return;

  const password = document.getElementById('register-password');
  const confirmation = document.getElementById('confirm-password');
  const validatePasswordMatch = () => {
    confirmation.setCustomValidity(
      confirmation.value && confirmation.value !== password.value ? 'Passwords do not match.' : ''
    );
  };

  password.addEventListener('input', validatePasswordMatch);
  confirmation.addEventListener('input', validatePasswordMatch);
  form.addEventListener('submit', event => {
    validatePasswordMatch();
    if (!form.checkValidity()) {
      event.preventDefault();
      form.reportValidity();
    }
  });
});
