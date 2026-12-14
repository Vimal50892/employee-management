if (!localStorage.getItem('token')) window.location.href = 'login.html';
document.getElementById('currentUser').textContent = localStorage.getItem('username') + ' (' + localStorage.getItem('role') + ')';
let editingId = null;
const isAdmin = localStorage.getItem('role') === 'ADMIN';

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
    editingId=emp.id;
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
        const actions = document.createElement('td');
        const editBtn = document.createElement('button');
        editBtn.className = 'btn btn-sm btn-outline-primary me-2';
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
        tr.appendChild(actions);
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
        if (e.status === 400) showFieldErrors(form, e.body.fieldErrors);
        else showAlert(e.message);
    }
});
document.getElementById('searchBtn').addEventListener('click', () => {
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
