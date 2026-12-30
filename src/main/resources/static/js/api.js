'use strict';
window.ResolveAPI = (() => {
    async function request(path, method = 'GET', body) {
        const csrf = method === "GET" ? null : await fetch("/api/csrf",{cache:"no-store",signal:AbortSignal.timeout(120000)}).then(r=>{if(!r.ok)throw Error("Could not verify session");return r.json();});
        const response = await fetch('/api' + path, {
            method, cache: 'no-store', signal:AbortSignal.timeout(120000), headers: { ...(csrf ? {[csrf.headerName]:csrf.token} : {}), Accept: 'application/json', ...(body === undefined ? {} : {'Content-Type': 'application/json'}) },
            ...(body === undefined ? {} : {body: JSON.stringify(body)})
        });
        if(response.status===401){location.replace("/login.html");throw Error("Session expired");}
        const text = await response.text();
        let data;
        try { data = text ? JSON.parse(text) : null; } catch { data = null; }
        if (!response.ok) {
            const fields = data?.validationErrors;
            const details = fields && typeof fields === 'object' ? Object.values(fields).join('; ') : '';
            throw new Error(details || data?.message || `Request failed (HTTP ${response.status}): ${method} /api${path.split('?')[0]}`);
        }
        if (text && data === null && text !== 'null') throw new Error('The service may be waking up. Please try again.');
        return data;
    }
    return {
        logout: async () => {const r=await fetch("/api/csrf",{cache:"no-store",signal:AbortSignal.timeout(120000)});if(!r.ok)throw Error("Could not sign out");const t=await r.json();const result=await fetch("/logout",{method:"POST",headers:{[t.headerName]:t.token}});if(!result.ok)throw Error("Could not sign out");location.replace("/login.html?logout");},
        me: () => request("/me"), users: () => request("/users"), createUser: b => request("/users","POST",b), activate: (id,b) => request(`/users/${id}`,"PATCH",b), password: b => request("/me/password","POST",b),
        dashboard: () => request('/dashboard'),
        summary: () => request('/dashboard/summary'),
        tickets: (filters = {}) => { const q = new URLSearchParams(Object.entries(filters).filter(([,v]) => v !== '')); return request('/tickets' + (q.size ? '?' + q : '')); },
        ticket: id => request(`/tickets/${id}`),
        history: id => request(`/tickets/${id}/history`),
        employees: () => request('/employees'), categories: () => request('/categories'),
        technicians: () => request('/technicians'), activeTechnicians: () => request('/technicians/active'),
        policies: () => request('/sla-policies'),
        create: body => request('/tickets', 'POST', body),
        assign: (id, body) => request(`/tickets/${id}/assign`, 'PATCH', body),
        status: (id, body) => request(`/tickets/${id}/status`, 'PATCH', body)
    };
})();
