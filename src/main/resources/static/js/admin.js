if (!localStorage.getItem('token')) {
    location.replace('login.html');
} else if (localStorage.getItem('role') !== 'ADMIN') {
    location.replace('employees.html');
} else {
    const view = new URLSearchParams(location.search).get('view');
    initAdmin(view === 'projects' ? 'projects' : 'departments');
}

function initAdmin(resource) {
    const path = '/' + resource;
    const label = resource.slice(0, -1);
    const tab = document.getElementById(resource);
    const form = document.querySelector('form');
    const input = document.getElementById('recordName');
    const save = document.getElementById('save');
    const cancel = document.getElementById('cancel');
    const message = document.getElementById('message');
    const rows = document.querySelector('tbody');
    let editingId = null;
    let editingVersion;

    tab.classList.add('active');
    tab.setAttribute('aria-current', 'page');
    document.querySelector('h1').textContent = tab.textContent;
    document.title = tab.textContent + ' · EMS';
    document.body.hidden = false;

    function edit(record) {
        editingId = record?.id ?? null;
        editingVersion = record?.version;
        input.value = record?.name ?? '';
        save.textContent = record ? 'Save changes' : 'Add ' + label;
        cancel.hidden = !record;
        if (record) input.focus();
    }

    function action(text, style, handler) {
        const button = document.createElement('button');
        button.className = 'btn btn-sm ms-2 btn-outline-' + style;
        button.textContent = text;
        button.onclick = handler;
        return button;
    }

    function render(records) {
        rows.replaceChildren();
        if (!records.length) {
            const cell = rows.insertRow().insertCell();
            cell.colSpan = 3;
            cell.textContent = 'No ' + resource + ' yet.';
        }
        for (const record of records) {
            const row = rows.insertRow();
            row.insertCell().textContent = record.id;
            const name = row.insertCell();
            name.className = 'text-break';
            name.textContent = record.name;
            const actions = row.insertCell();
            actions.className = 'text-end text-nowrap';
            actions.append(
                action('Edit', 'primary', () => edit(record)),
                action('Delete', 'danger', () => {
                    if (confirm('Delete ' + label + ' “' + record.name + '”?')) {
                        run(async () => {
                            await apiFetch(path + '/' + record.id, {method: 'DELETE'});
                            if (editingId === record.id) edit();
                        }, 'Deleted successfully.');
                    }
                })
            );
        }
    }

    async function run(change, success = '') {
        const controls = document.querySelectorAll('main button, main input');
        controls.forEach(control => control.disabled = true);
        message.className = 'text-secondary';
        message.textContent = change ? 'Saving…' : 'Loading…';
        let saved = false;
        try {
            if (change) {
                await change();
                saved = true;
            }
            render(await apiFetch(path));
            message.className = 'text-success';
            message.textContent = success;
        } catch (error) {
            message.className = 'alert alert-danger';
            message.textContent = saved ? 'Changes saved. Reload to refresh the list.' : error.message;
            if (saved) rows.replaceChildren();
        } finally {
            controls.forEach(control => control.disabled = false);
        }
    }

    cancel.onclick = () => edit();
    form.onsubmit = event => {
        event.preventDefault();
        const creating = editingId === null;
        run(async () => {
            await apiFetch(creating ? path : path + '/' + editingId, {
                method: creating ? 'POST' : 'PUT',
                body: JSON.stringify({name: input.value.trim(), version: editingVersion})
            });
            edit();
        }, creating ? 'Created successfully.' : 'Changes saved.');
    };
    edit();
    run();
}
