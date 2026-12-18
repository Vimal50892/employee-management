document.getElementById('loginForm').addEventListener('submit',async (event)=>{
    event.preventDefault();
    const alertBox=document.getElementById('alert');
    alertBox.classList.add('d-none');
    try{
        const auth=await apiFetch('/auth/login',{
            method:'POST',
            body:JSON.stringify({
                username:document.getElementById('username').value,
                password:document.getElementById('password').value
            })
        });
        localStorage.setItem('token',auth.token);
        localStorage.setItem('username',auth.username);
        localStorage.setItem('role',auth.role);
        window.location.href='employees.html';
    }
    catch(e){
        alertBox.textContent = e.status === 401? 'Invalid username or password' : e.message;
        alertBox.classList.remove('d-none')
    }
});