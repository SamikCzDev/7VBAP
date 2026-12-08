// Shared rendering helpers.

export const SURFACES = {
    CLAY: 'Clay',
    HARDCOURT: 'Hard court',
    PARQUET: 'Parquet',
    SYNTHETIC: 'Synthetic',
    ARTIFICIAL_TURF: 'Artificial turf',
    GRASS: 'Grass',
    SAND: 'Sand',
    WATER: 'Water',
};

const ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

/** Escapes text for safe insertion into an HTML template. */
export function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, character => ESCAPES[character]);
}

const priceFormat = new Intl.NumberFormat('en-GB', { minimumFractionDigits: 0, maximumFractionDigits: 2 });
const dateFormat = new Intl.DateTimeFormat('en-GB', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' });

export const formatPrice = value => `${priceFormat.format(value)} CZK`;
export const formatDate = isoDateTime => dateFormat.format(new Date(isoDateTime));
/** "08:00:00" or "2027-01-15T08:00:00" -> "08:00" */
export const formatTime = value => (value.includes('T') ? value.split('T')[1] : value).slice(0, 5);

/** Today's date in local time as YYYY-MM-DD. */
export function today() {
    const now = new Date();
    const pad = number => String(number).padStart(2, '0');
    return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/** A string literal for a filter expression; a quote is written doubled. */
export const quote = value => `'${String(value).replace(/'/g, "''")}'`;

export function toast(message, type = 'info') {
    const element = document.createElement('div');
    element.className = `toast ${type}`;
    element.textContent = message;
    document.getElementById('toasts').append(element);
    setTimeout(() => element.remove(), 4500);
}

/** Handles an error of an action that is not tied to a form. */
export function reportError(error) {
    console.error(error);
    toast(error.message || 'Something went wrong', 'error');
}

/**
 * Shows API errors in a form: field errors go below the matching element (found by the
 * data-field or name attribute), everything else into the .form-error block.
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

/** Pagination controls; onChange receives the new page number (zero-based). */
export function pagination(page, onChange) {
    const element = document.createElement('div');
    element.className = 'pagination';
    if (page.totalPages <= 1) {
        return element;
    }
    element.innerHTML = `
        <button class="secondary small" data-step="-1" ${page.page === 0 ? 'disabled' : ''}>← Previous</button>
        <span class="muted">Page ${page.page + 1} of ${page.totalPages} · ${page.totalElements} records</span>
        <button class="secondary small" data-step="1" ${page.page + 1 >= page.totalPages ? 'disabled' : ''}>Next →</button>`;
    element.addEventListener('click', event => {
        const step = Number(event.target.dataset.step);
        if (step) {
            onChange(page.page + step);
        }
    });
    return element;
}

/** Opens the modal dialog with the given content and returns its element. */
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
 * A dialog with a form. onSubmit receives the FormData; on an API error the errors are shown
 * in the form and the dialog stays open.
 */
export function formDialog({ title, fields, submitLabel = 'Save', onSubmit }) {
    const form = document.createElement('form');
    form.className = 'form';
    form.noValidate = true;
    form.innerHTML = `
        <h2>${esc(title)}</h2>
        ${fields}
        <div class="form-error" role="alert"></div>
        <div class="form-actions">
            <button type="button" class="secondary" data-close>Cancel</button>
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
