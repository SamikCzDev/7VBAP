// Sdílené pomocné funkce pro vykreslování.

export const SURFACES = {
    CLAY: 'Antuka',
    HARDCOURT: 'Tvrdý povrch',
    PARQUET: 'Parkety',
    SYNTHETIC: 'Umělý povrch',
    ARTIFICIAL_TURF: 'Umělá tráva',
    GRASS: 'Tráva',
    SAND: 'Písek',
    WATER: 'Voda',
};

const ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

/** Escapuje text pro bezpečné vložení do HTML šablony. */
export function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, character => ESCAPES[character]);
}

const priceFormat = new Intl.NumberFormat('cs-CZ', { style: 'currency', currency: 'CZK', maximumFractionDigits: 2 });
const dateFormat = new Intl.DateTimeFormat('cs-CZ', { weekday: 'short', day: 'numeric', month: 'numeric', year: 'numeric' });

export const formatPrice = value => priceFormat.format(value);
export const formatDate = isoDateTime => dateFormat.format(new Date(isoDateTime));
/** "08:00:00" nebo "2027-01-15T08:00:00" -> "08:00" */
export const formatTime = value => (value.includes('T') ? value.split('T')[1] : value).slice(0, 5);

/** Dnešní datum v místním čase jako YYYY-MM-DD. */
export function today() {
    const now = new Date();
    const pad = number => String(number).padStart(2, '0');
    return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/** Řetězcový literál pro výraz filtru; apostrof se zdvojuje. */
export const quote = value => `'${String(value).replace(/'/g, "''")}'`;

export function toast(message, type = 'info') {
    const element = document.createElement('div');
    element.className = `toast ${type}`;
    element.textContent = message;
    document.getElementById('toasts').append(element);
    setTimeout(() => element.remove(), 4500);
}

/** Ošetří chybu akce mimo formulář. */
export function reportError(error) {
    console.error(error);
    toast(error.message || 'Něco se pokazilo', 'error');
}

/**
 * Zobrazí chyby z API ve formuláři: chyby polí pod příslušný prvek (podle atributu
 * data-field nebo name), ostatní do bloku .form-error.
 */
export function showFormErrors(form, error) {
    clearFormErrors(form);
    const unmatched = [];
    Object.entries(error.fieldErrors ?? {}).forEach(([field, message]) => {
        const name = CSS.escape(field);
        const input = form.querySelector(`[data-field="${name}"], [name="${name}"]`);
        if (!input) {
            unmatched.push(message);
            return;
        }
        const note = document.createElement('div');
        note.className = 'field-error';
        note.textContent = message;
        input.closest('label, .field')?.append(note);
    });
    const summary = form.querySelector('.form-error');
    if (summary && (unmatched.length || Object.keys(error.fieldErrors ?? {}).length === 0)) {
        summary.textContent = unmatched.length ? unmatched.join(' ') : error.message;
    }
}

export function clearFormErrors(form) {
    form.querySelectorAll('.field-error').forEach(element => element.remove());
    const summary = form.querySelector('.form-error');
    if (summary) {
        summary.textContent = '';
    }
}

/** Ovládání stránkování; onChange dostane číslo nové stránky (od nuly). */
export function pagination(page, onChange) {
    const element = document.createElement('div');
    element.className = 'pagination';
    if (page.totalPages <= 1) {
        return element;
    }
    element.innerHTML = `
        <button class="secondary small" data-step="-1" ${page.page === 0 ? 'disabled' : ''}>← Předchozí</button>
        <span class="muted">Strana ${page.page + 1} z ${page.totalPages} · ${page.totalElements} záznamů</span>
        <button class="secondary small" data-step="1" ${page.page + 1 >= page.totalPages ? 'disabled' : ''}>Další →</button>`;
    element.addEventListener('click', event => {
        const step = Number(event.target.dataset.step);
        if (step) {
            onChange(page.page + step);
        }
    });
    return element;
}

/** Otevře modální dialog s daným obsahem a vrátí jeho element. */
export function openDialog(content) {
    const dialog = document.getElementById('dialog');
    dialog.replaceChildren();
    if (typeof content === 'string') {
        dialog.innerHTML = content;
    } else {
        dialog.append(content);
    }
    dialog.showModal();
    return dialog;
}

export function closeDialog() {
    document.getElementById('dialog').close();
}

/**
 * Dialog s formulářem. onSubmit dostane FormData; při chybě API se chyby zobrazí
 * ve formuláři a dialog zůstane otevřený.
 */
export function formDialog({ title, fields, submitLabel = 'Uložit', onSubmit }) {
    const form = document.createElement('form');
    form.className = 'form';
    form.noValidate = true;
    form.innerHTML = `
        <h2>${esc(title)}</h2>
        ${fields}
        <div class="form-error" role="alert"></div>
        <div class="form-actions">
            <button type="button" class="secondary" data-close>Zrušit</button>
            <button type="submit">${esc(submitLabel)}</button>
        </div>`;
    form.querySelector('[data-close]').addEventListener('click', closeDialog);
    form.addEventListener('submit', async event => {
        event.preventDefault();
        try {
            await onSubmit(new FormData(form), form);
            closeDialog();
        } catch (error) {
            showFormErrors(form, error);
        }
    });
    openDialog(form);
    return form;
}
