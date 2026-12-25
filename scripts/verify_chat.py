"""Live Groq + secured MCP check; requires the configured chatbot running."""
import json
import urllib.request
from verify_security import request, token

assert request('http://localhost:8058/chat?query=Hello')[0] == 401
assert request('http://localhost:8058/chat?query=Hello', token('client1'))[0] == 403
req = urllib.request.Request('http://localhost:8058/chat?query=List%20all%20customer%20names%20using%20the%20customer%20tool',
    headers={'Authorization': 'Bearer ' + token('adviser')})
with urllib.request.urlopen(req, timeout=90) as response:
    answer = response.read().decode()
assert all(name.casefold() in answer.casefold() for name in ['Mohamed', 'Imane', 'Yassine']), answer
print('PASS: chatbot requires adviser role; Groq retrieved all three seeded customers through secured MCP')
print(answer)
