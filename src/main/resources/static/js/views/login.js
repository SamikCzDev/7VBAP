import { api } from '../api.js';
import { session } from '../session.js';
import { showFormErrors, toast } from '../ui.js';

const DEMO_ACCOUNTS = [
    { label: 'Administrator', email: 'admin@sportres.cz', password: 'Admin123!' },
    { label: 'User', email: 'user@sportres.cz', password: 'User1234!' },
];

export function renderLogin(container) {
    let mode = 'login';

    function draw() {
        const registering = mode === 'register';
        container.innerHTML = `
            <div class="card auth">
                <h1>${registering ? 'Sign up' : 'Log in'}</h1>
                <form class="form" novalidate>
                    ${registering ? `
                    <label>Full name
                        <input name="fullName" autocomplete="name" required>
                    </label>` : ''}
                    <label>E-mail
                        <input name="email" type="email" autocomplete="email" required>
                    </label>
                    <label>Password ${registering ? '<span class="muted">(at least 8 characters)</span>' : ''}
                        <input name="password" type="password" required
                               autocomplete="${registering ? 'new-password' : 'current-password'}">
                    </label>
                    <div class="form-error" role="alert"></div>
                    <div class="form-actions">
                        <button type="button" class="secondary" data-toggle>
                            ${registering ? 'I already have an account' : 'Create an account'}
                        </button>
                        <button type="submit">${registering ? 'Sign up' : 'Log in'}</button>
                    </div>
                </form>
                ${registering ? '' : `
                <div class="demo-accounts muted">
                    Demo accounts:<br>
                    ${DEMO_ACCOUNTS.map((account, index) =>
                        `<button type="button" class="secondary small" data-demo="${index}">${account.label}</button>`)
                        .join(' ')}
                </div>`}
            </div>`;

        const form = container.querySelector('form');
        container.querySelector('[data-toggle]').addEventListener('click', () => {
            mode = registering ? 'login' : 'register';
            draw();
        });
        container.querySelectorAll('[data-demo]').forEach(button =>
            button.addEventListener('click', () => {
                const account = DEMO_ACCOUNTS[Number(button.dataset.demo)];
                form.elements.email.value = account.email;
                form.elements.password.value = account.password;
            }));
        form.addEventListener('submit', async event => {
            event.preventDefault();
            const data = Object.fromEntries(new FormData(form));
            try {
                const response = registering ? await api.auth.register(data) : await api.auth.login(data);
                session.start(response); // the router then redirects to the home page
                toast(`Welcome, ${response.user.fullName}`);
            } catch (error) {
                showFormErrors(form, error);
            }
        });
    }

    draw();
}
