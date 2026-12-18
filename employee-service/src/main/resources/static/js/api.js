const API_BASE="/api";

function logout(){
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('role');
    window.location.href='login.html';
}

async function apiFetch(path,options={}){
    const headers= {
        'Content-Type':'application/json',
        ...(options.headers || {})
    };
    const token=localStorage.getItem('token');
    if(token){
        headers['Authorization']='Bearer '+token;
    }
    const res=await fetch(API_BASE+path,{...options,headers});
    if(res.status===401 && !path.startsWith('/auth/')){
        logout();
        throw new Error('Session expired');
    }
    if(res.status===204){
        return null;
    }
    const body=await res.json().catch(()=>null);
    if(!res.ok){
        const err=new Error(
            body?.message || 'Request Failed ('+res.status+')'
        )
        err.status=res.status;
        err.body=body;
        throw err;
    }
    return body;
}
