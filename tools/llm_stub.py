"""A stand-in for an OpenAI-style chat completions endpoint, for Maid Brain's client test. Answers every request after a
short delay with a canned reply in TLM's 'chat---tts' form (a different one when the last user message is a Maid Brain
report to word, JSON for a Maid Brain diary, a tool call written out as text (DSML) when it says MARKUP PLEASE, a real
tool call (place_list) when it says TOOL PLEASE, then an answer to the tool's result; 0.14.0: a report to word that says
STEP PLEASE, with tools offered, gets a real go_to_place call to "dock", then her words; 0.17.0: ROUTINE PLEASE gets a
routine_draft call with a place that doesn't exist, then the fixed one, then her words) and logs each request body to a
JSONL file."""
import json, sys, time, threading
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler

LOG = sys.argv[2]
DELAY = float(sys.argv[3]) if len(sys.argv) > 3 else 2.5
count = 0
lock = threading.Lock()

class H(BaseHTTPRequestHandler):
    def do_POST(self):
        global count
        body = self.rfile.read(int(self.headers.get('Content-Length', 0)))
        try:
            req = json.loads(body)
        except Exception:
            req = {'raw': body.decode('utf-8', 'replace')}
        with lock:
            count += 1
            n = count
            with open(LOG, 'a', encoding='utf-8') as f:
                f.write(json.dumps({'n': n, 'path': self.path, 'request': req}, ensure_ascii=False) + '\n')
        time.sleep(DELAY)
        last = ''
        for m in req.get('messages', []) if isinstance(req, dict) else []:
            if m.get('role') == 'user' and isinstance(m.get('content'), str):
                last = m['content']
        said = last.split('</context>')[-1]  # the message itself: her context (with her latest report) comes before it
        everything = ' '.join(m.get('content', '') for m in req.get('messages', []) if isinstance(m, dict) and isinstance(m.get('content'), str)) if isinstance(req, dict) else ''
        diary = 'writing in your personal journal' in everything
        msgs = req.get('messages', []) if isinstance(req, dict) else []
        tool_turn = bool(msgs) and isinstance(msgs[-1], dict) and msgs[-1].get('role') == 'tool'
        step = '[Maid Brain event' in said and 'STEP PLEASE' in said
        if step and not tool_turn and isinstance(req, dict) and req.get('tools'):
            # 0.14.0: a report she can act on: the next step of the plan, as a real tool call
            out = {"id": f"stub-{n}", "object": "chat.completion", "created": int(time.time()), "model": req.get("model", "stub"),
                   "choices": [{"index": 0, "message": {"role": "assistant", "content": "", "tool_calls": [
                       {"id": f"call_step_{n}", "type": "function", "function": {"name": "go_to_place", "arguments": json.dumps({"name": "dock", "then": "return"})}}]},
                       "finish_reason": "tool_calls"}],
                   "usage": {"prompt_tokens": 120, "completion_tokens": 30, "total_tokens": 150}}
            data = json.dumps(out).encode()
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.send_header('Content-Length', str(len(data)))
            self.end_headers()
            self.wfile.write(data)
            return
        if 'TOOL PLEASE' in said and not tool_turn and isinstance(req, dict) and req.get('tools'):
            # 0.13.0: a real tool call (OpenAI form), for the Mind tab's trace
            out = {"id": f"stub-{n}", "object": "chat.completion", "created": int(time.time()), "model": req.get("model", "stub"),
                   "choices": [{"index": 0, "message": {"role": "assistant", "content": "", "tool_calls": [
                       {"id": f"call_stub_{n}", "type": "function", "function": {"name": "place_list", "arguments": "{}"}}]},
                       "finish_reason": "tool_calls"}],
                   "usage": {"prompt_tokens": 120, "completion_tokens": 30, "total_tokens": 150}}
            data = json.dumps(out).encode()
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.send_header('Content-Length', str(len(data)))
            self.end_headers()
            self.wfile.write(data)
            return
        routine = 'ROUTINE PLEASE' in said
        if routine and isinstance(req, dict) and req.get('tools'):
            # 0.17.0: a routine drafted through routine_draft: first with a place that doesn't exist, then fixed, then her words
            result = msgs[-1].get('content', '') if tool_turn else ''
            if not tool_turn or 'Not saved' in result:
                place = 'feild' if not tool_turn else 'field'
                routine_json = json.dumps({"steps": [{"do": "go_to", "place": place}, {"do": "look_around"}, {"do": "report", "text": "The field is fine."}]})
                out = {"id": f"stub-{n}", "object": "chat.completion", "created": int(time.time()), "model": req.get("model", "stub"),
                       "choices": [{"index": 0, "message": {"role": "assistant", "content": "", "tool_calls": [
                           {"id": f"call_routine_{n}", "type": "function", "function": {"name": "routine_draft",
                            "arguments": json.dumps({"name": "Field check", "routine": routine_json})}}]},
                           "finish_reason": "tool_calls"}],
                       "usage": {"prompt_tokens": 120, "completion_tokens": 30, "total_tokens": 150}}
                data = json.dumps(out).encode()
                self.send_response(200)
                self.send_header('Content-Type', 'application/json')
                self.send_header('Content-Length', str(len(data)))
                self.end_headers()
                self.wfile.write(data)
                return
        if tool_turn and routine:
            reply = f"I've written the routine \"Field check\" for us, Master! (reply {n})"
        elif tool_turn and step:
            reply = f"The way was clear, so I'm off to the dock next, Master! (reply {n})"
        elif tool_turn:
            # after a tool call: her answer
            reply = f"Here are our places, Master. (reply {n})"
        elif diary:
            # Maid Brain's end-of-day diary: JSON, no '---'
            reply = json.dumps({"entries": [{"kind": "told", "text": "Master said dinner is at seven; I should set the table early.", "importance": 3}],
                                "diary": f"A busy day of talking with Master. Tomorrow I'll set the table before seven. (diary {n})"})
        elif 'MARKUP PLEASE' in said:
            # 0.12.1: a tool call written out as text, as DeepSeek did in play (the call doesn't come through as a real one)
            reply = ('<\uff5c\uff5cDSML\uff5c\uff5c calls>\n<\uff5c\uff5cDSML\uff5c\uff5c invoke name="go_to_place">\n'
                     '<\uff5c\uff5cDSML\uff5c\uff5c parameter name="name" string="true">Beach</\uff5c\uff5cDSML\uff5c\uff5c parameter>\n'
                     '</\uff5c\uff5cDSML\uff5c\uff5c invoke>\n</\uff5c\uff5cDSML\uff5c\uff5c calls>')
        elif '[Maid Brain event' in last:
            # a report Maid Brain asks her to word
            reply = f"Ow, that hurt, Master! I'll be more careful. (reply {n})"
        else:
            reply = f"Dinner at seven, understood! I'll set the table early. (reply {n})"
        out = {"id": f"stub-{n}", "object": "chat.completion", "created": int(time.time()), "model": req.get("model", "stub"),
               "choices": [{"index": 0, "message": {"role": "assistant", "content": reply if diary else reply + "---" + reply}, "finish_reason": "stop"}],
               # 0.26.8: DeepSeek's cache figures, for the Mind trace's usage line
               "usage": {"prompt_tokens": 120, "completion_tokens": 30, "total_tokens": 150, "prompt_cache_hit_tokens": 96, "prompt_cache_miss_tokens": 24}}
        data = json.dumps(out).encode()
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.send_header('Content-Length', str(len(data)))
        self.end_headers()
        self.wfile.write(data)
    def log_message(self, *a):
        pass

ThreadingHTTPServer(('127.0.0.1', int(sys.argv[1])), H).serve_forever()
