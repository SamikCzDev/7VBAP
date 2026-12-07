import { api } from '../api.js';
import { session } from '../session.js';
import { showFormErrors, toast } from '../ui.js';

const DEMO_ACCOUNTS = [
    { label: 'Správce', email: 'admin@sportres.cz', password: 'Admin123!' },
    { label: 'Uživatel', email: 'user@sportres.cz', password: 'User1234!' },
];

export function renderLogin(container) {
    let mode = 'login';

    function draw() {
        const registering = mode === 'register';
        container.innerHTML = `
            <div class="card auth">
                <h1>${registering ? 'Registrace' : 'Přihlášení'}</h1>
                <form class="form" novalidate>
                    ${registering ? `
                    <label>Jméno a příjmení
                        <input name="fullName" autocomplete="name" required>
                    </label>` : ''}
                    <label>E-mail
                        <input name="email" type="email" autocomplete="email" required>
                    </label>
                    <label>Heslo ${registering ? '<span class="muted">(alespoň 8 znaků)</span>' : ''}
                        <input name="password" type="password" required
                               autocomplete="${registering ? 'new-password' : 'current-password'}">
                    </label>
                    <div class="form-error" role="alert"></div>
                    <div class="form-actions">
                        <button type="button" class="secondary" data-toggle>
                            ${registering ? 'Už mám účet' : 'Vytvořit účet'}
                        </button>
                        <button type="submit">${registering ? 'Zaregistrovat' : 'Přihlásit'}</button>
                    </div>
                </form>
                ${registering ? '' : `
                <div class="demo-accounts muted">
                    Ukázkové účty:<br>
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
                session.start(response); // router po přihlášení přesměruje na úvodní stránku
                toast(`Vítejte, ${response.user.fullName}`);
            } catch (error) {
                showFormErrors(form, error);
            }
        });
    }

    draw();
}
