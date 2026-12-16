const form = document.getElementById('registerForm');
const message = document.getElementById('message');

form.addEventListener('submit', async event => {
    event.preventDefault();
    const username = form.elements.username.value.trim();
    const password = form.elements.password.value;
    message.className = 'alert alert-danger';
    if (!username || !password.trim()) {
        message.textContent = 'Enter a username and password.';
        return;
    }
    if (password !== form.elements.confirmation.value) {
        message.textContent = 'Passwords do not match.';
        return;
    }

    const submit = form.querySelector('button');
    submit.disabled = true;
    message.textContent = 'Creating account…';
    message.className = 'alert alert-info';
    try {
        await apiFetch('/auth/register', {
            method: 'POST',
            body: JSON.stringify({username, password})
        });
        form.reset();
        form.hidden = true;
        message.className = 'alert alert-success';
        message.textContent = 'Account created. You can now log in.';
    } catch (error) {
        message.className = 'alert alert-danger';
        message.textContent = error.status === 409 ? 'Username already taken.' : error.message;
        submit.disabled = false;
    }
});
