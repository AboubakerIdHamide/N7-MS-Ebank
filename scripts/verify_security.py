"""Local demo: real Keycloak JWTs, ownership, roles and MCP protection."""
import json
import urllib.error
import urllib.parse
import urllib.request


def request(url, token=None, data=None, headers=None):
    headers = dict(headers or {})
    if token:
        headers['Authorization'] = 'Bearer ' + token
    try:
        with urllib.request.urlopen(urllib.request.Request(url, data=data, headers=headers), timeout=15) as response:
            body = response.read()
            return response.status, json.loads(body) if body else None
    except urllib.error.HTTPError as error:
        return error.code, None


def token(username):
    status, body = request('http://localhost:8080/realms/ebank/protocol/openid-connect/token', data=urllib.parse.urlencode({
        'grant_type': 'password', 'client_id': 'ebank-test', 'username': username, 'password': 'demo123!'
    }).encode())
    assert status == 200, (username, status)
    return body['access_token']


if __name__ == '__main__':
    assert request('http://localhost:9999/ebank-service/accounts')[0] == 401, 'Anonymous accounts must return 401'
    assert request('http://localhost:9999/ebank-service/accounts', 'invalid-token')[0] == 401
    client1, client2, adviser = (token(user) for user in ['client1', 'client2', 'adviser'])
    status, mine = request('http://localhost:9999/ebank-service/accounts', client1)
    assert status == 200 and len(mine) == 2 and all(a['customerId'] == 1 for a in mine)
    assert all(a['customer']['id'] == 1 for a in mine), 'Feign must forward the user token'
    assert all(a['customer']['name'] == 'Yasser El Amrani' for a in mine), mine
    assert {a['id']: a['balance'] for a in mine} == {
        'ACC-1001': 42750.5, 'ACC-1002': 128400.0
    }, mine
    status, via_gateway = request('http://localhost:9999/ebank-service/accounts', client1, headers={'Origin': 'http://localhost:4200'})
    assert status == 200 and len(via_gateway) == 2, ('Gateway', status)
    preflight = urllib.request.Request('http://localhost:9999/ebank-service/accounts', method='OPTIONS', headers={'Origin':'http://localhost:4200','Access-Control-Request-Method':'GET','Access-Control-Request-Headers':'authorization'})
    with urllib.request.urlopen(preflight, timeout=10) as response:
        assert response.headers.get('Access-Control-Allow-Origin') == 'http://localhost:4200'
    assert request('http://localhost:9999/ebank-service/accounts/' + mine[0]['id'], client2)[0] == 403
    assert request('http://localhost:9999/ebank-service/accounts/customer/1', client2)[0] == 403
    assert request('http://localhost:9999/customer-service/customers/1', client2)[0] == 403
    assert request('http://localhost:9999/customer-service/customers', client1)[0] == 403
    assert request('http://localhost:9999/ebank-service/accounts', client1, data=b'{}', headers={'Content-Type': 'application/json'})[0] == 403
    status, all_accounts = request('http://localhost:9999/ebank-service/accounts', adviser)
    assert status == 200 and len(all_accounts) == 6
    assert request('http://localhost:9999/customer-service/customers', adviser)[0] == 200
    assert request('http://localhost:9999/customer-service/mcp', client1)[0] == 403
    assert request('http://localhost:9999/ebank-service/mcp')[0] == 401
    print('PASS: anonymous denial, own-account filtering, cross-client denial, adviser access, write denial, Feign and MCP protection')

    status, service = request('http://localhost:8080/realms/ebank/protocol/openid-connect/token', data=urllib.parse.urlencode({
        'grant_type': 'client_credentials', 'client_id': 'ebankbot-service', 'client_secret': 'local-demo-bot-secret'
    }).encode())
    assert status == 200
    for port in [8056, 8057]:
        headers = {'Authorization': 'Bearer ' + service['access_token'], 'Accept': 'application/json, text/event-stream', 'Content-Type': 'application/json'}
        def rpc(payload):
            route = 'customer-service' if port == 8056 else 'ebank-service'
            req = urllib.request.Request(f'http://localhost:9999/{route}/mcp', data=json.dumps(payload).encode(), headers=headers)
            with urllib.request.urlopen(req, timeout=15) as response:
                session = response.headers.get('Mcp-Session-Id')
                if session: headers['Mcp-Session-Id'] = session
                text = response.read().decode()
                if not text: return None
                return json.loads(next((line[5:].strip() for line in text.splitlines() if line.startswith('data:') and line[5:].strip().startswith('{')), text))
        result = rpc({'jsonrpc':'2.0', 'id':1, 'method':'initialize','params':{'protocolVersion':'2025-06-18','capabilities':{},'clientInfo':{'name':'ebank-check','version':'1'}}})
        assert 'result' in result, result
        rpc({'jsonrpc':'2.0','method':'notifications/initialized'})
        result = rpc({'jsonrpc':'2.0','id':2,'method':'tools/list'})
        assert len(result['result']['tools']) == 3, result
    print('PASS: service-account authentication and MCP initialization/tool discovery on both services')
