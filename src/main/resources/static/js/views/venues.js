import { api } from '../api.js';
import { SURFACES, esc, formatPrice, formatTime, pagination, quote, reportError } from '../ui.js';

const PAGE_SIZE = 6;
const SORTS = {
    'name,asc': 'Název A–Z',
    'hourlyPrice,asc': 'Nejlevnější',
    'hourlyPrice,desc': 'Nejdražší',
    'capacity,desc': 'Největší kapacita',
    'city,asc': 'Město A–Z',
};

export async function renderVenues(container) {
    const sports = await api.sports.list();

    container.innerHTML = `
        <div class="page-head">
            <div>
                <h1>Sportoviště</h1>
                <p class="muted">Vyberte si hřiště, kurt nebo halu a zarezervujte si termín.</p>
            </div>
        </div>
        <form class="card filters" novalidate>
            <div class="form-row">
                <label>Město obsahuje
                    <input name="city" placeholder="např. Ostrava">
                </label>
                <label>Sport
                    <select name="sport">
                        <option value="">Všechny</option>
                        ${sports.map(sport => `<option>${esc(sport.name)}</option>`).join('')}
                    </select>
                </label>
                <label>Cena do (Kč/h)
                    <input name="maxPrice" type="number" min="0" step="10">
                </label>
                <label>Typ
                    <select name="indoor">
                        <option value="">Kryté i venkovní</option>
                        <option value="true">Jen kryté</option>
                        <option value="false">Jen venkovní</option>
                    </select>
                </label>
                <label>Řazení
                    <select name="sort">
                        ${Object.entries(SORTS).map(([value, label]) => `<option value="${value}">${label}</option>`).join('')}
                    </select>
                </label>
            </div>
            <label>Vlastní výraz filtru <span class="muted">(volitelné, spojí se s poli výše přes AND)</span>
                <input name="expression" class="mono" spellcheck="false"
                       placeholder="(surface eq CLAY OR surface eq GRASS) AND capacity ge 4">
            </label>
            <div class="form-actions">
                <span class="filter-expression spacer" data-expression></span>
                <button type="button" class="secondary" data-reset>Vymazat</button>
                <button type="submit">Hledat</button>
            </div>
        </form>
        <div data-results></div>`;

    const form = container.querySelector('form');
    const results = container.querySelector('[data-results]');

    async function load(page = 0) {
        const filter = buildFilter(form);
        container.querySelector('[data-expression]').textContent =
            filter ? `filter=${filter}` : 'bez filtru';
        try {
            const data = await api.venues.page({ filter, page, size: PAGE_SIZE, sort: form.elements.sort.value });
            results.replaceChildren(venueGrid(data.content), pagination(data, load));
        } catch (error) {
            reportError(error);
        }
    }

    form.addEventListener('submit', event => {
        event.preventDefault();
        load();
    });
    form.querySelectorAll('select').forEach(select => select.addEventListener('change', () => load()));
    form.querySelector('[data-reset]').addEventListener('click', () => {
        form.reset();
        load();
    });

    await load();
}

/** Složí hodnoty formuláře do výrazu pokročilého filtru API. */
function buildFilter(form) {
    const { city, sport, maxPrice, indoor, expression } = form.elements;
    const conditions = [];
    if (city.value.trim()) {
        conditions.push(`city ct ${quote(city.value.trim())}`);
    }
    if (sport.value) {
        conditions.push(`sports cv ${quote(sport.value)}`);
    }
    if (maxPrice.value) {
        conditions.push(`hourlyPrice le ${Number(maxPrice.value)}`);
    }
    if (indoor.value) {
        conditions.push(`indoor eq ${indoor.value}`);
    }
    if (expression.value.trim()) {
        conditions.push(`(${expression.value.trim()})`);
    }
    return conditions.join(' AND ');
}

function venueGrid(venues) {
    const grid = document.createElement('div');
    if (venues.length === 0) {
        grid.className = 'card empty';
        grid.textContent = 'Filtru neodpovídá žádné sportoviště.';
        return grid;
    }
    grid.className = 'grid';
    grid.innerHTML = venues.map(venue => `
        <a class="card venue-card" href="#/venues/${venue.id}">
            <h2>${esc(venue.name)}</h2>
            <div class="muted">${esc(venue.address)}, ${esc(venue.city)}</div>
            <div class="tags">
                ${venue.sports.map(sport => `<span class="tag">${esc(sport.name)}</span>`).join('')}
                <span class="tag neutral">${SURFACES[venue.surface] ?? esc(venue.surface)}</span>
                <span class="tag neutral">${venue.indoor ? 'Kryté' : 'Venkovní'}</span>
            </div>
            <div class="venue-meta">
                <span class="muted">${formatTime(venue.opensAt)}–${formatTime(venue.closesAt)} · až ${venue.capacity} osob</span>
                <span class="price">${formatPrice(venue.hourlyPrice)} <small>/ h</small></span>
            </div>
        </a>`).join('');
    return grid;
}
