import { api } from '../api.js';
import { SURFACES, esc, formDialog, formatPrice, formatTime, pagination, reportError, toast } from '../ui.js';
import { reservationTable } from './reservations.js';

const PAGE_SIZE = 10;

const TABS = {
    venues: { label: 'Sportoviště', render: venuesTab },
    sports: { label: 'Sporty', render: sportsTab },
    equipment: { label: 'Vybavení', render: equipmentTab },
    reservations: { label: 'Rezervace', render: reservationsTab },
    users: { label: 'Uživatelé', render: usersTab },
};

export async function renderAdmin(container) {
    container.innerHTML = `
        <div class="page-head"><h1>Administrace</h1></div>
        <div class="tabs" role="tablist">
            ${Object.entries(TABS).map(([key, tab]) =>
                `<button role="tab" data-tab="${key}">${tab.label}</button>`).join('')}
        </div>
        <div data-panel></div>`;
    const panel = container.querySelector('[data-panel]');

    async function show(key) {
        container.querySelectorAll('[data-tab]').forEach(button =>
            button.classList.toggle('active', button.dataset.tab === key));
        panel.replaceChildren();
        try {
            await TABS[key].render(panel);
        } catch (error) {
            reportError(error);
        }
    }

    container.querySelector('.tabs').addEventListener('click', event => {
        if (event.target.dataset.tab) {
            show(event.target.dataset.tab);
        }
    });
    await show('venues');
}

/** Potvrdí a provede smazání; chybu (např. 409) ukáže jako toast. */
async function confirmDelete(label, remove, reload) {
    if (!confirm(`Opravdu smazat „${label}“?`)) {
        return;
    }
    try {
        await remove();
        toast('Smazáno');
        await reload();
    } catch (error) {
        reportError(error);
    }
}

/** Napojí tlačítka s data-action na obsluhu; záznam se dohledá podle data-id. */
function bindRowActions(element, items, handlers) {
    element.addEventListener('click', event => {
        const button = event.target.closest('button[data-action]');
        if (button) {
            handlers[button.dataset.action](items.find(item => item.id === Number(button.dataset.id)));
        }
    });
}

const rowActions = id => `
    <td class="actions">
        <button class="secondary small" data-action="edit" data-id="${id}">Upravit</button>
        <button class="danger small" data-action="delete" data-id="${id}">Smazat</button>
    </td>`;

// ---------- sportoviště ----------

async function venuesTab(panel) {
    const sports = await api.sports.list();

    async function load(page = 0) {
        const data = await api.venues.page({ page, size: PAGE_SIZE, sort: 'name,asc' });
        const reload = () => load(data.page).catch(reportError);
        const card = document.createElement('div');
        card.className = 'card table-wrap';
        card.innerHTML = `
            <div class="form-actions" style="margin-bottom:.5rem">
                <button data-new>+ Nové sportoviště</button>
            </div>
            <table>
                <thead><tr><th>Název</th><th>Město</th><th>Sporty</th><th>Povrch</th>
                    <th>Otevřeno</th><th class="num">Cena / h</th><th></th></tr></thead>
                <tbody>${data.content.map(venue => `
                    <tr>
                        <td>${esc(venue.name)}</td>
                        <td>${esc(venue.city)}</td>
                        <td>${venue.sports.map(sport => esc(sport.name)).join(', ')}</td>
                        <td>${SURFACES[venue.surface] ?? esc(venue.surface)}</td>
                        <td class="nowrap">${formatTime(venue.opensAt)}–${formatTime(venue.closesAt)}</td>
                        <td class="num">${formatPrice(venue.hourlyPrice)}</td>
                        ${rowActions(venue.id)}
                    </tr>`).join('')}</tbody>
            </table>`;
        card.querySelector('[data-new]').addEventListener('click', () => venueDialog(null, sports, reload));
        bindRowActions(card, data.content, {
            edit: venue => venueDialog(venue, sports, reload),
            delete: venue => confirmDelete(venue.name, () => api.venues.remove(venue.id), reload),
        });
        panel.replaceChildren(card, pagination(data, nextPage => load(nextPage).catch(reportError)));
    }

    await load();
}

function venueDialog(venue, sports, reload) {
    const selected = new Set((venue?.sports ?? []).map(sport => sport.id));
    formDialog({
        title: venue ? 'Úprava sportoviště' : 'Nové sportoviště',
        fields: `
            <label>Název <input name="name" value="${esc(venue?.name)}"></label>
            <div class="form-row">
                <label>Adresa <input name="address" value="${esc(venue?.address)}"></label>
                <label>Město <input name="city" value="${esc(venue?.city)}"></label>
            </div>
            <div class="form-row">
                <label>Povrch
                    <select name="surface">
                        ${Object.entries(SURFACES).map(([value, label]) =>
                            `<option value="${value}" ${venue?.surface === value ? 'selected' : ''}>${label}</option>`).join('')}
                    </select>
                </label>
                <label>Kapacita <input name="capacity" type="number" min="1" value="${venue?.capacity ?? ''}"></label>
                <label>Cena / h <input name="hourlyPrice" type="number" min="0" step="0.01" value="${venue?.hourlyPrice ?? ''}"></label>
            </div>
            <div class="form-row">
                <label>Otevírá <input name="opensAt" type="time" value="${venue ? formatTime(venue.opensAt) : '08:00'}"></label>
                <label>Zavírá <input name="closesAt" type="time" value="${venue ? formatTime(venue.closesAt) : '20:00'}"></label>
                <label>Typ
                    <select name="indoor">
                        <option value="true" ${venue?.indoor ? 'selected' : ''}>Kryté</option>
                        <option value="false" ${venue && !venue.indoor ? 'selected' : ''}>Venkovní</option>
                    </select>
                </label>
            </div>
            <div class="field" data-field="sportIds">
                <label>Sporty</label>
                <div class="checks">
                    ${sports.map(sport => `
                        <label><input type="checkbox" name="sportIds" value="${sport.id}"
                            ${selected.has(sport.id) ? 'checked' : ''}>${esc(sport.name)}</label>`).join('')}
                </div>
            </div>`,
        onSubmit: async data => {
            const number = name => (data.get(name) === '' ? null : Number(data.get(name)));
            const payload = {
                name: data.get('name'),
                address: data.get('address'),
                city: data.get('city'),
                surface: data.get('surface'),
                indoor: data.get('indoor') === 'true',
                capacity: number('capacity'),
                hourlyPrice: number('hourlyPrice'),
                opensAt: data.get('opensAt') || null,
                closesAt: data.get('closesAt') || null,
                sportIds: data.getAll('sportIds').map(Number),
            };
            await (venue ? api.venues.update(venue.id, payload) : api.venues.create(payload));
            toast('Sportoviště uloženo');
            await reload();
        },
    });
}

// ---------- číselníky: sporty a vybavení ----------

async function sportsTab(panel) {
    await catalogTab(panel, {
        resource: api.sports,
        newLabel: '+ Nový sport',
        columns: [{ title: 'Název', cell: sport => esc(sport.name) }],
        dialogTitle: sport => (sport ? 'Úprava sportu' : 'Nový sport'),
        fields: sport => `<label>Název <input name="name" value="${esc(sport?.name)}"></label>`,
        toPayload: data => ({ name: data.get('name') }),
    });
}

async function equipmentTab(panel) {
    await catalogTab(panel, {
        resource: api.equipment,
        newLabel: '+ Nové vybavení',
        columns: [
            { title: 'Název', cell: item => esc(item.name) },
            { title: 'Půjčovné / ks', cell: item => formatPrice(item.rentalPrice), numeric: true },
            { title: 'Kusů celkem', cell: item => item.totalQuantity, numeric: true },
        ],
        dialogTitle: item => (item ? 'Úprava vybavení' : 'Nové vybavení'),
        fields: item => `
            <label>Název <input name="name" value="${esc(item?.name)}"></label>
            <div class="form-row">
                <label>Půjčovné / ks <input name="rentalPrice" type="number" min="0" step="0.01" value="${item?.rentalPrice ?? ''}"></label>
                <label>Kusů celkem <input name="totalQuantity" type="number" min="0" step="1" value="${item?.totalQuantity ?? ''}"></label>
            </div>`,
        toPayload: data => ({
            name: data.get('name'),
            rentalPrice: data.get('rentalPrice') === '' ? null : Number(data.get('rentalPrice')),
            totalQuantity: data.get('totalQuantity') === '' ? null : Number(data.get('totalQuantity')),
        }),
    });
}

/** Obecná správa jednoduchého číselníku (seznam + dialog pro vytvoření a úpravu). */
async function catalogTab(panel, { resource, newLabel, columns, dialogTitle, fields, toPayload }) {
    async function load() {
        const items = await resource.list();
        const reload = () => load().catch(reportError);
        const edit = item => formDialog({
            title: dialogTitle(item),
            fields: fields(item),
            onSubmit: async data => {
                await (item ? resource.update(item.id, toPayload(data)) : resource.create(toPayload(data)));
                toast('Uloženo');
                await reload();
            },
        });

        const card = document.createElement('div');
        card.className = 'card table-wrap';
        card.innerHTML = `
            <div class="form-actions" style="margin-bottom:.5rem"><button data-new>${newLabel}</button></div>
            <table>
                <thead><tr>
                    ${columns.map(column => `<th class="${column.numeric ? 'num' : ''}">${column.title}</th>`).join('')}
                    <th></th>
                </tr></thead>
                <tbody>${items.map(item => `
                    <tr>
                        ${columns.map(column => `<td class="${column.numeric ? 'num' : ''}">${column.cell(item)}</td>`).join('')}
                        ${rowActions(item.id)}
                    </tr>`).join('')}</tbody>
            </table>`;
        card.querySelector('[data-new]').addEventListener('click', () => edit(null));
        bindRowActions(card, items, {
            edit,
            delete: item => confirmDelete(item.name, () => resource.remove(item.id), reload),
        });
        panel.replaceChildren(card);
    }

    await load();
}

// ---------- všechny rezervace ----------

async function reservationsTab(panel) {
    panel.innerHTML = `
        <form class="card filters" novalidate>
            <label>Výraz filtru
                <input name="filter" class="mono" spellcheck="false"
                       placeholder="status eq CONFIRMED AND (city eq 'Ostrava' OR totalPrice gt 1000)">
            </label>
            <div class="form-actions">
                <span class="muted spacer">Pole: id, status, startTime, endTime, totalPrice, venueId, venueName,
                    city, userEmail, equipment (cv)</span>
                <button type="submit">Filtrovat</button>
            </div>
        </form>
        <div data-results></div>`;
    const form = panel.querySelector('form');
    const results = panel.querySelector('[data-results]');

    async function load(page = 0) {
        try {
            const data = await api.reservations.page({
                filter: form.elements.filter.value.trim(), page, size: PAGE_SIZE, sort: 'startTime,desc',
            });
            results.replaceChildren(
                reservationTable(data.content, { showUser: true, onChanged: () => load(data.page) }),
                pagination(data, load));
        } catch (error) {
            reportError(error);
        }
    }

    form.addEventListener('submit', event => {
        event.preventDefault();
        load();
    });
    await load();
}

// ---------- uživatelé ----------

async function usersTab(panel) {
    async function load(page = 0) {
        const data = await api.users.page({ page, size: PAGE_SIZE, sort: 'email,asc' });
        const card = document.createElement('div');
        card.className = 'card table-wrap';
        card.innerHTML = `
            <table>
                <thead><tr><th>E-mail</th><th>Jméno</th><th>Role</th></tr></thead>
                <tbody>${data.content.map(user => `
                    <tr>
                        <td>${esc(user.email)}</td>
                        <td>${esc(user.fullName)}</td>
                        <td><span class="tag ${user.role === 'ADMIN' ? '' : 'neutral'}">${user.role}</span></td>
                    </tr>`).join('')}</tbody>
            </table>`;
        panel.replaceChildren(card, pagination(data, nextPage => load(nextPage).catch(reportError)));
    }

    await load();
}
