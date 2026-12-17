if (!localStorage.getItem('token')) window.location.href = 'login.html';
document.getElementById('currentUser').textContent = localStorage.getItem('username') + ' (' + localStorage.getItem('role') + ')';
let editingId = null;
let editingVersion;
const isAdmin = localStorage.getItem('role') === 'ADMIN';
document.getElementById("adminLinks").hidden = !isAdmin;

let currentPage=0;
const PAGE_SIZE=10;

function showAlert(message,type='danger'){
    const al=document.getElementById('alert');
    al.className='alert alert-'+type;
    al.textContent=message;
}

async function loadDepartments(){
    try{
        const departments = await apiFetch('/departments');
        const select = document.getElementById('departmentId');
        departments.forEach(d => {
            const opt = document.createElement('option');
            opt.value = d.id;
            opt.textContent = d.name;
            select.appendChild(opt);
        });
    }
    catch(e){
        showAlert(e.status===404?'Department not found':e.message)
    }
}

function startEdit(emp){
    const form=document.getElementById('employeeForm');
    clearErrors(form);
    editingId = emp.id;
    editingVersion = emp.version;
    form.elements['name'].value=emp.name;
    form.elements['salary'].value=emp.salary ?? '';
    form.elements['departmentId'].value=emp.departmentId ?? '';
    form.elements['email'].value=emp.email;
    document.getElementById('saveBtn').textContent='Update';
    document.getElementById('cancelBtn').classList.remove('d-none');
    form.scrollIntoView({behavior:'smooth'});
}

function resetForm() {
    const form = document.getElementById('employeeForm');
    form.reset();
    clearErrors(form);
    editingId = null;
    document.getElementById('saveBtn').textContent = 'Add';
    document.getElementById('cancelBtn').classList.add('d-none');
}

async function deleteEmployee(emp){
    if (!confirm('Delete ' + emp.name + '? This cannot be undone.')) return;
    try {
        await apiFetch('/employees/' + emp.id, { method: 'DELETE' });
        showAlert('Employee deleted', 'success');
        loadEmployees();
    } catch (e) {
        showAlert(e.status === 403 ? 'Only admins can delete employees' :
            e.message);
    }
}
document.getElementById('cancelBtn').addEventListener('click', resetForm);
async function loadEmployees(){
    const params=new URLSearchParams(
        {
            page:currentPage,
            size:PAGE_SIZE,
            sort:'name,asc'
        }
    );
    const name=document.getElementById('search').value.trim();
    if(name){
        params.set('name',name);
    }
    try{
        const page=await apiFetch('/employees?'+params);
        clearAlert();
        renderRows(page.content);
        document.getElementById('pageInfo').textContent =
            'Page ' + (page.page + 1) +
            ' of ' + Math.max(page.totalPages, 1);
        document.getElementById('prevBtn').disabled = page.page === 0;
        document.getElementById('nextBtn').disabled = page.last;
    }
    catch(e){
        showAlert(e.message);
    }
}

function projectCell(emp, actions) {
    const cell = document.createElement('td');
    const names = document.createElement('div');
    names.className = 'd-flex flex-wrap gap-1 py-1';
    cell.append(names);

    function renderProjects() {
        names.replaceChildren();
        if (!emp.projectNames?.length) names.textContent = 'Unassigned';
        for (const name of emp.projectNames || []) {
            const badge = document.createElement('span');
            badge.className = 'badge rounded-pill bg-primary-subtle text-primary-emphasis fw-normal text-wrap text-break px-2 py-1';
            badge.textContent = name;
            names.append(badge);
        }
    }
    renderProjects();

    const manage = document.createElement('button');
    manage.className = 'btn btn-sm btn-outline-secondary text-nowrap';
    manage.textContent = 'Manage projects';
    manage.setAttribute('aria-haspopup', 'dialog');
    manage.setAttribute('aria-label', 'Manage projects for ' + emp.name);
    actions.append(manage);

    const picker = document.getElementById('projectDialog').content.firstElementChild.cloneNode(true);
    picker.querySelector('p').textContent = emp.name;
    picker.querySelector('.btn-close').addEventListener('click', () => picker.close());
    const form = picker.querySelector('form');
    const select = picker.querySelector('select');
    const assigned = picker.querySelector('.assigned-projects');
    const status = picker.querySelector('[role="status"]');
    cell.append(picker);

    let busy = false;
    manage.addEventListener('click', async () => {
        picker.showModal();
        if (busy) return;
        busy = true;
        assigned.replaceChildren();
        form.hidden = true;
        status.className = 'small text-secondary';
        status.textContent = 'Loading projects…';
        try {
            const projects = await apiFetch('/projects');
            const ids = new Set(emp.projectIds);
            const label = project => project.name + ' (#' + project.id + ')';
            for (const project of projects) {
                if (!ids.has(project.id)) continue;
                const row = document.createElement('div');
                row.className = 'd-flex align-items-center justify-content-between gap-3 border-top py-2';
                const remove = document.createElement('button');
                remove.type = 'button';
                remove.className = 'btn btn-sm btn-outline-danger';
                remove.textContent = 'Unassign';
                remove.setAttribute('aria-label', 'Unassign ' + label(project) + ' from ' + emp.name);
                remove.addEventListener('click', () => changeAssignment(project.id, 'DELETE'));
                row.append(label(project), remove);
                assigned.append(row);
            }
            const available = projects.filter(p => !ids.has(p.id));
            if (!available.length) {
                status.textContent = projects.length ? 'All projects assigned.' : 'No projects available.';
                return;
            }
            select.replaceChildren(new Option('Choose project', ''));
            for (const project of available) select.add(new Option(label(project), project.id));
            status.textContent = '';
            form.hidden = false;
        } catch (error) {
            status.className = 'small text-danger';
            status.textContent = error.message;
        } finally {
            busy = false;
        }
    });

    form.addEventListener('submit', event => {
        event.preventDefault();
        if (select.value) changeAssignment(select.value, 'POST');
    });

    async function changeAssignment(projectId, method) {
        if (busy) return;
        busy = true;
        picker.inert = true;
        status.textContent = '';
        try {
            const updated = await apiFetch('/employees/' + emp.id + '/projects/' + projectId, { method });
            Object.assign(emp, updated);
            renderProjects();
            picker.close();
            loadEmployees();
            showAlert(method === 'POST' ? 'Project assigned.' : 'Project unassigned.', 'success');
        } catch (error) {
            status.className = 'small text-danger';
            status.textContent = error.message;
        } finally {
            busy = false;
            picker.inert = false;
        }
    }
    return cell;
}

function renderRows(employees){
    const tbody=document.getElementById('rows');
    tbody.innerHTML = '';
    employees.forEach(emp => {

        const tr = document.createElement('tr');
        [emp.name, emp.email, emp.departmentName || '-',
            emp.salary].forEach(value => {
            const td = document.createElement('td');
            td.textContent = value;
            tr.appendChild(td);
        });
        const actionCell = document.createElement('td');
        const actions = document.createElement('div');
        actions.className = 'd-flex flex-wrap gap-2 py-1';
        actionCell.append(actions);
        tr.appendChild(projectCell(emp, actions));
        const editBtn = document.createElement('button');
        editBtn.className = 'btn btn-sm btn-outline-primary';
        editBtn.textContent = 'Edit';
        editBtn.addEventListener('click', () => startEdit(emp));
        actions.appendChild(editBtn);
        if (isAdmin) {
            const deleteBtn = document.createElement('button');
            deleteBtn.className = 'btn btn-sm btn-outline-danger';
            deleteBtn.textContent = 'Delete';
            deleteBtn.addEventListener('click', () => deleteEmployee(emp));
            actions.appendChild(deleteBtn);
        }
        tr.appendChild(actionCell);
        tbody.appendChild(tr);
    });
}

function clearErrors(form) {
    form.querySelectorAll('.is-invalid').forEach(el => el.classList.remove('is-invalid'));
}
function showFieldErrors(form, fieldErrors) {
    Object.entries(fieldErrors || {}).forEach(([field, message]) => {
        const input = form.querySelector('#' + field);
        if (!input) return;
        input.classList.add('is-invalid');
        input.nextElementSibling.textContent = message;
    });
}

function clearAlert() {
    const al = document.getElementById('alert');
    al.className = 'alert d-none';
    al.textContent = '';
}

document.getElementById('employeeForm').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = event.target;
    clearErrors(form);
    const payload = {
        version: editingId ? editingVersion : undefined,
        name: form.elements['name'].value,
        email: form.email.value,
        salary: form.salary.value === '' ? null : Number(form.salary.value),
        departmentId: form.departmentId.value === '' ? null :
            Number(form.departmentId.value)
    };
    try {
        const path = editingId
            ? '/employees/' + editingId
            : '/employees';

        const method = editingId ? 'PUT' : 'POST';

        await apiFetch(path, {
            method,
            body: JSON.stringify(payload)
        });

        showAlert(
            editingId ? 'Employee updated' : 'Employee added',
            'success'
        );

        resetForm();
        loadEmployees();
    } catch (e) {
        if (e.status === 400 && e.body?.fieldErrors) {
            showFieldErrors(form, e.body.fieldErrors);
            return;
        }
        // Keep the draft and its original version until the user reopens the row.
        if (editingId && e.status === 409) await loadEmployees();
        showAlert(e.message);
    }
});
document.getElementById('searchForm').addEventListener('submit', event => {
    event.preventDefault();
    currentPage = 0; loadEmployees();
});
document.getElementById('prevBtn').addEventListener('click', () => {
    currentPage--; loadEmployees();
});
document.getElementById('nextBtn').addEventListener('click', () => {
    currentPage++; loadEmployees();
});
loadDepartments();
loadEmployees();
