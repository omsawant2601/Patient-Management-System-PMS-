import { useEffect,useState } from 'react';
import { useForm } from 'react-hook-form';
import { yupResolver } from '@hookform/resolvers/yup';
import * as yup from 'yup';
import { Pencil,Plus } from 'lucide-react';
import { userApi } from '../api/modules';
import { useAuth } from '../context/AuthContext';
import { Loading,ErrorState,Modal,Badge } from '../components/common';
import { apiError } from '../utils/errors';

const emailField=yup.string().email().nullable().transform((value,originalValue)=>originalValue===''?null:value);
const createSchema=yup.object({
 fullName:yup.string().required().max(150),
 username:yup.string().required().max(100),
 email:emailField,
 mobile:yup.string().required().matches(/^[6-9][0-9]{9}$/),
 password:yup.string().min(10).max(128).required(),
 role:yup.string().oneOf(['DOCTOR','RECEPTIONIST']).required(),
});
const updateSchema=yup.object({
 fullName:yup.string().required().max(150),
 email:emailField,
 mobile:yup.string().required().matches(/^[6-9][0-9]{9}$/),
});

export default function UsersPage(){
 const {user,updateCurrentUser}=useAuth();
 const [rows,setRows]=useState([]),[loading,setLoading]=useState(true),[error,setError]=useState(''),[modal,setModal]=useState(false),[edit,setEdit]=useState(null);
 const {register,handleSubmit,reset,formState:{errors,isSubmitting}}=useForm({resolver:yupResolver(edit?updateSchema:createSchema)});
 const load=async()=>{setLoading(true);setError('');try{const response=await userApi.list();setRows(response.data.data||[])}catch(e){setError(apiError(e))}finally{setLoading(false)}};
 useEffect(()=>{load()},[]);
 const openCreate=()=>{setEdit(null);reset({fullName:'',username:'',email:'',mobile:'',password:'',role:'RECEPTIONIST'});setModal(true)};
 const openEdit=account=>{setEdit(account);reset({fullName:account.fullName,email:account.email||'',mobile:account.mobile});setModal(true)};
 const save=async values=>{setError('');try{
  if(edit){
   const response=await userApi.update(edit.id,values);
   if(edit.id===user?.id)updateCurrentUser(response.data.data);
  }else await userApi.create(values);
  setModal(false);await load();
 }catch(e){setError(apiError(e))}};
 const toggle=async account=>{if(!confirm(`${account.active?'Deactivate':'Activate'} ${account.fullName}?`))return;try{await userApi.setStatus(account.id,!account.active);await load()}catch(e){setError(apiError(e))}};
 const clinicDoctor=user?.clinicDoctor===true;

 return <>
  <div className="toolbar"><h2 style={{margin:0}}>Clinic users</h2><button className="btn btn-primary" onClick={openCreate}><Plus size={17}/>{clinicDoctor?'Add user':'Add receptionist'}</button></div>
  {loading?<Loading/>:error?<ErrorState message={error}/>:<div className="card table-wrap"><table className="table"><thead><tr><th>Name</th><th>Username</th><th>Email</th><th>Mobile</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead><tbody>{rows.map(account=><tr key={account.id}><td>{account.fullName}</td><td>{account.username}</td><td>{account.email||'-'}</td><td>{account.mobile}</td><td>{account.role}</td><td><Badge status={account.active?'ACTIVE':'INACTIVE'}/></td><td>{clinicDoctor&&account.role==='DOCTOR'&&<button className="btn btn-secondary" onClick={()=>openEdit(account)} title={`Edit ${account.fullName}`}><Pencil size={15}/><span className="sr-only">Edit doctor</span></button>} {' '}<button className={`btn ${account.active?'btn-danger':'btn-secondary'}`} onClick={()=>toggle(account)}>{account.active?'Deactivate':'Activate'}</button></td></tr>)}</tbody></table></div>}
  <Modal title={edit?'Edit doctor':'Add clinic user'} open={modal} onClose={()=>setModal(false)}><form onSubmit={handleSubmit(save)}><div className="form-grid">
   <div className="field"><label>Full name</label><input className="input" {...register('fullName')}/><div className="error">{errors.fullName?.message}</div></div>
   {!edit&&<div className="field"><label>Username</label><input className="input" {...register('username')}/><div className="error">{errors.username?.message}</div></div>}
   <div className="field"><label>Email</label><input className="input" type="email" {...register('email')}/><div className="error">{errors.email?.message}</div></div>
   <div className="field"><label>Mobile</label><input className="input" {...register('mobile')}/><div className="error">{errors.mobile?.message}</div></div>
   {!edit&&<><div className="field"><label>Temporary password</label><input className="input" type="password" {...register('password')}/><div className="error">{errors.password?.message}</div></div><div className="field"><label>Role</label><select className="select" {...register('role')}><option value="RECEPTIONIST">Receptionist</option>{clinicDoctor&&<option value="DOCTOR">Doctor</option>}</select><div className="error">{errors.role?.message}</div></div></>}
  </div>{error&&<div className="error" role="alert" style={{marginTop:10}}>{error}</div>}<button className="btn btn-primary" style={{marginTop:16}} disabled={isSubmitting}>{edit?'Save changes':'Create user'}</button></form></Modal>
 </>;
}
