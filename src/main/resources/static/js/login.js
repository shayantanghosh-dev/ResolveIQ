'use strict';
(async()=>{
 const $=id=>document.getElementById(id),message=$('message'),button=$('login');
 const show=$('showPassword');
 show.onchange=()=>{const type=show.checked?'text':'password';$('passwordInput').type=type;if($('confirmPassword'))$('confirmPassword').type=type;};
 const request=async(path,options={})=>{
   const response=await fetch(path,{cache:'no-store',signal:AbortSignal.timeout(120000),...options});
   if(!response.headers.get('content-type')?.includes('application/json')&&response.ok)throw Error('The service is waking up. Refresh in a moment.');
   return response;
 };
 try{
  const r=await request('/api/csrf');if(!r.ok)throw Error('Service temporarily unavailable. Please refresh.');
  const t=await r.json();
  const response=await request('/api/registration');if(!response.ok)throw Error('Unable to check registration. Please refresh.');
  const registration=await response.json();
  message.textContent='';
  if($('csrf')){$('csrf').name=t.parameterName;$('csrf').value=t.token;}
  if($('registrationLink'))$('registrationLink').hidden=!registration.enabled;
  if($('publicDemo'))$('publicDemo').hidden=!registration.demoEnabled;
  button.disabled=false;
  if($('tryDemo'))$('tryDemo').onclick=async()=>{
   const demoButton=$('tryDemo');demoButton.disabled=true;button.disabled=true;message.textContent='Preparing your sample workspace…';
   try{const r=await request('/api/demo',{method:'POST',headers:{[t.headerName]:t.token}});if(!r.ok)throw Error(r.status===429?'Too many attempts. Please wait a minute.':r.status===503?'Demo capacity reached. Please try later.':'Could not create demo workspace.');const v=await r.json();const form=$('signInForm');form.elements.username.value=v.username;form.elements.password.value=v.password;form.submit();}
   catch(e){message.textContent=e.message;demoButton.disabled=false;button.disabled=false;}
  };
  const q=new URLSearchParams(location.search);
  if(q.has('error'))message.textContent='Invalid credentials or inactive account.';
  if(q.has('rate_limited'))message.textContent='Too many sign-in attempts. Please wait a minute and try again.';
  if(q.has('logout'))message.textContent='You have signed out.';
  if(q.has('registered')){
   const username=sessionStorage.getItem('resolveiq-registered-user');sessionStorage.removeItem('resolveiq-registered-user');
   if(username)$('signInForm').elements.username.value=username;
   message.textContent=username?'Account created. Sign in as '+username+'.':'Account created. You can now sign in.';
  }
  if($('signup')){
   const form=$('signup'),details=$('personalDetails'),notice=$('registrationNotice');
   if(!registration.enabled){notice.textContent='Registration is not enabled on this deployment.';button.disabled=true;return;}
   if(registration.demoEnabled){
    notice.textContent='Create a disposable employee account using a unique demo password. Your sign-in username will start with demo_. Free hosting may reset accounts and tickets. Do not enter personal information.';
    form.elements.username.placeholder='Choose a username';
    form.elements.username.pattern=String.raw`[a-z0-9_\-]{3,24}`;
    form.elements.username.maxLength=24;
   }else{
    notice.textContent='Create an employee account. Technician and administrator access is managed by administrators.';
    details.hidden=false;details.querySelectorAll('input').forEach(input=>{input.disabled=false;input.required=true;});
    form.elements.username.pattern=String.raw`[A-Za-z0-9._\-]{3,100}`;
   }
   form.onsubmit=async e=>{
    e.preventDefault();
    if(form.elements.password.value!==$('confirmPassword').value){message.textContent='Passwords do not match.';return;}
    if(new TextEncoder().encode(form.elements.password.value).length>72){message.textContent='Password must be at most 72 UTF-8 bytes.';return;}
    button.disabled=true;message.textContent='Creating your account…';
    try{
     const r=await request('/api/signup',{method:'POST',headers:{'Content-Type':'application/json',[t.headerName]:t.token},body:JSON.stringify(Object.fromEntries(new FormData(form)))});
     if(!r.ok)throw Error(({403:'Registration is disabled.',409:'Username or email already in use.',400:'Check your username and password requirements.',429:'Too many attempts. Please wait a minute.',503:'Demo capacity reached. Please try later.'})[r.status]||'Registration failed.');
     const v=await r.json();sessionStorage.setItem('resolveiq-registered-user',v.username);location.replace('/login.html?registered');
    }catch(x){message.textContent=x.message;button.disabled=false;}
   };
  }
 }catch(e){message.textContent=e.message||'Unable to connect. Refresh to retry.';}
})();
