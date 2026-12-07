import { session } from './session.js';

/** Chyba vrácená API ve formátu RFC 7807 (ProblemDetail). */
export class ApiError extends Error {
    constructor(status, problem) {
        super(problem?.detail || problem?.title || `Požadavek selhal (HTTP ${status})`);
        this.status = status;
        this.fieldErrors = problem?.errors ?? {};
    }
}

async function request(method, path, body) {
    const headers = { Accept: 'application/json' };
    if (body !== undefined) {
        headers['Content-Type'] = 'application/json';
    }
    if (session.token) {
        headers.Authorization = `Bearer ${session.token}`;
    }

    const response = await fetch(`/api${path}`, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
    });
    if (response.status === 204) {
        return null;
    }
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        if (response.status === 401 && session.isLoggedIn) {
            session.end(); // token vypršel nebo je neplatný
        }
        throw new ApiError(response.status, data);
    }
    return data;
}

/** Sestaví query string a vynechá prázdné hodnoty. */
function query(params) {
    const search = new URLSearchParams();
    Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, value);
        }
    });
    const text = search.toString();
    return text ? `?${text}` : '';
}

function crud(path) {
    return {
        list: () => request('GET', path),
        get: id => request('GET', `${path}/${id}`),
        create: data => request('POST', path, data),
        update: (id, data) => request('PUT', `${path}/${id}`, data),
        remove: id => request('DELETE', `${path}/${id}`),
    };
}

export const api = {
    auth: {
        login: credentials => request('POST', '/auth/login', credentials),
        register: data => request('POST', '/auth/register', data),
    },
    users: {
        page: params => request('GET', `/users${query(params)}`),
    },
    sports: crud('/sports'),
    equipment: crud('/equipment'),
    venues: {
        ...crud('/venues'),
        page: params => request('GET', `/venues${query(params)}`),
        availability: (id, date) => request('GET', `/venues/${id}/availability${query({ date })}`),
    },
    reservations: {
        ...crud('/reservations'),
        page: params => request('GET', `/reservations${query(params)}`),
    },
};
