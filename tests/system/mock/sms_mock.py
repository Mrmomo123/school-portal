import http.server, sys, os, urllib.parse
D = os.path.dirname(os.path.abspath(__file__))
class H(http.server.BaseHTTPRequestHandler):
    def do_POST(self):
        body = self.rfile.read(int(self.headers.get('Content-Length', 0))).decode()
        mode = open(os.path.join(D, 'mode.txt')).read().strip()
        auth = self.headers.get('Authorization')
        with open(os.path.join(D, 'requests.log'), 'a') as f:
            f.write(f"{auth}|{urllib.parse.parse_qs(body)}\n")
        if auth != 'Bearer test-key':
            code, msg = 401, '{"status":"unauthorized"}'
        elif mode == 'ok':
            code, msg = 200, '{"status":"success","id":"MSG123"}'
        else:
            code, msg = 503, '{"status":"error","reason":"gateway down"}'
        self.send_response(code); self.end_headers(); self.wfile.write(msg.encode())
    def log_message(self, *a): pass
http.server.HTTPServer(('127.0.0.1', 9988), H).serve_forever()
