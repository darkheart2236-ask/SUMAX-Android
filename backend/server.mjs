import http from 'node:http';
import { timingSafeEqual } from 'node:crypto';
const { OPENAI_API_KEY, SUMAX_TOKEN, OPENAI_MODEL, PORT='8080' }=process.env;
const missingConfig=Object.entries({OPENAI_API_KEY,SUMAX_TOKEN,OPENAI_MODEL}).filter(([,value])=>!value?.trim()).map(([key])=>key);
if(missingConfig.length) console.error('Missing required configuration: '+missingConfig.join(', '));
const send=(res,status,data)=>{res.writeHead(status,{'Content-Type':'application/json','Cache-Control':'no-store'});res.end(JSON.stringify(data));};
const modes={Hunter:'Be analytical, energetic and practical. Break complex tasks into actionable steps.',Shadow:'Be calm, concise and strategic. Prioritize the most effective next action without unnecessary drama.',Guardian:'Be warm, patient and practical. Acknowledge expressed feelings without assuming them.'};
const server=http.createServer({requestTimeout:30000,headersTimeout:10000,maxHeaderSize:8192},async(req,res)=>{
 if(req.method==='GET'&&req.url==='/health')return send(res,missingConfig.length?503:200,{ok:!missingConfig.length});
 if(req.method!=='POST'||req.url!=='/chat')return send(res,404,{error:'Not found'});
 if(missingConfig.length)return send(res,503,{error:'AI gateway not configured'});
 const a=Buffer.from(req.headers.authorization||''),b=Buffer.from('Bearer '+SUMAX_TOKEN);
 if(a.length!==b.length||!timingSafeEqual(a,b))return send(res,401,{error:'Unauthorized'});
 try{
 let size=0;const chunks=[];for await(const chunk of req){size+=chunk.length;if(size>16384)return send(res,413,{error:'Too large'});chunks.push(chunk);}
 const {message,mode,history=[]}=JSON.parse(Buffer.concat(chunks).toString());
 if(typeof message!=='string'||!message.trim()||message.length>4000||!Object.hasOwn(modes,mode))return send(res,400,{error:'Invalid input'});
 if(!Array.isArray(history)||history.length>8||history.some(x=>!x||!['user','assistant'].includes(x.role)||typeof x.content!=='string'||!x.content.trim()||x.content.length>1000))return send(res,400,{error:'Invalid history'});
 const context=history.map(({role,content})=>({role,content}));
 let upstream;
 try{upstream=await fetch('https://api.openai.com/v1/chat/completions',{method:'POST',headers:{Authorization:'Bearer '+OPENAI_API_KEY,'Content-Type':'application/json'},body:JSON.stringify({model:OPENAI_MODEL,messages:[{role:'system',content:'You are SUMAX, an Android assistant. '+modes[mode]+' Respond in the language of the latest user message unless asked otherwise. Use conversation history when relevant. Be accurate about uncertainty. Never claim to have performed phone actions or accessed device data unless explicitly confirmed by the application. Keep spoken responses concise by default. Begin each response with exactly one emotion tag from [calm], [happy], [thinking], [surprised], [sad], [angry], [excited], reflecting your intended expression. Then write the spoken response.'},...context,{role:'user',content:message}],max_completion_tokens:500}),signal:AbortSignal.timeout(20000)});}catch(error){return send(res,error?.name==='TimeoutError'?504:502,{error:'AI provider unavailable'});}
 if(!upstream.ok)return send(res,502,{error:'AI provider unavailable'});
 let data;try{data=await upstream.json();}catch{return send(res,502,{error:'Invalid AI provider response'});}
 const reply=data.choices?.[0]?.message?.content;
 if(typeof reply!=='string'||!reply.trim())return send(res,502,{error:'Empty response'});
 const match=reply.match(/^\s*\[(calm|happy|thinking|surprised|sad|angry|excited)\]\s*/i);
 const spoken=match?reply.slice(match[0].length).trim():reply.trim();
 if(!spoken)return send(res,502,{error:'Empty response'});
 return send(res,200,{reply:spoken,emotion:match?match[1].toLowerCase():'calm'});
 }catch{return send(res,400,{error:'Request failed'});}
});
server.keepAliveTimeout=5000;
server.listen(Number(PORT),'0.0.0.0');
