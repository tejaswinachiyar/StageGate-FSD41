import { defineConfig, loadEnv } from 'vite';
export default defineConfig(({mode})=>{
  const env=loadEnv(mode,process.cwd(),'');
  const backend=env.BACKEND_URL||'http://localhost:8080';
  const proxy={'/api':{target:backend,changeOrigin:true,configure(server){
    server.on('proxyReq',(proxy,request)=>{
      if(request.headers.origin==='http://'+request.headers.host)proxy.removeHeader('origin');
    });
  }}};
  return {server:{port:5173,strictPort:true,proxy},preview:{port:4173,proxy}};
});
