// The signed-in user and their JWT; kept in localStorage so it survives a page reload.
const STORAGE_KEY = 'sportres.session';
const listeners = new Set();

function load() {
    try {
        const stored = JSON.parse(localStorage.getItem(STORAGE_KEY));
        return stored && new Date(stored.expiresAt) > new Date() ? stored : null;
    } catch {
        return null;
    }
}

let current = load();

export const session = {
    get token() {
        return current?.token ?? null;
    },
    get user() {
        return current?.user ?? null;
    },
    get isLoggedIn() {
        return current !== null;
    },
    get isAdmin() {
        return current?.user.role === 'ADMIN';
    },
    /** @param authResponse response of /api/auth/login or /register */
    start(authResponse) {
        current = {
            token: authResponse.token,
            expiresAt: authResponse.expiresAt,
            user: authResponse.user,
        };
        localStorage.setItem(STORAGE_KEY, JSON.stringify(current));
        notify();
    },
    end() {
        current = null;
        localStorage.removeItem(STORAGE_KEY);
        notify();
    },
    onChange(listener) {
        listeners.add(listener);
    },
};

function notify() {
    listeners.forEach(listener => listener());
}
