"""Verify the credit request API using real local Keycloak tokens."""
import json
import urllib.error
import urllib.parse
import urllib.request


BASE = 'http://localhost:9999/credit-service/credit-requests'
SERVICE_BASE = 'http://localhost:8059/credit-requests'


def request(url, token=None, body=None):
    headers = {'Content-Type': 'application/json'} if body is not None else {}
    if token:
        headers['Authorization'] = 'Bearer ' + token
    data = json.dumps(body).encode() if body is not None else None
    try:
        with urllib.request.urlopen(urllib.request.Request(url, data=data, headers=headers), timeout=15) as response:
            payload = response.read()
            return response.status, json.loads(payload) if payload else None
    except urllib.error.HTTPError as error:
        return error.code, None


def token(username):
    data = urllib.parse.urlencode({
        'grant_type': 'password', 'client_id': 'ebank-test',
        'username': username, 'password': 'demo123!'
    }).encode()
    with urllib.request.urlopen(urllib.request.Request(
            'http://localhost:8080/realms/ebank/protocol/openid-connect/token', data=data), timeout=15) as response:
        return json.load(response)['access_token']


if __name__ == '__main__':
    assert request(SERVICE_BASE)[0] == 401, 'Anonymous service requests must be rejected'
    assert request(BASE)[0] == 401, 'Anonymous Gateway requests must be rejected'
    preflight = urllib.request.Request(BASE, method='OPTIONS', headers={
        'Origin': 'http://localhost:4200', 'Access-Control-Request-Method': 'POST',
        'Access-Control-Request-Headers': 'authorization,content-type'
    })
    with urllib.request.urlopen(preflight, timeout=10) as response:
        assert response.headers.get('Access-Control-Allow-Origin') == 'http://localhost:4200'
    client1, client2, adviser = (token(user) for user in ('client1', 'client2', 'adviser'))
    status, created = request(BASE, client1, {'amount': 120000, 'durationMonths': 48})
    assert status == 201, ('Create request', status)
    assert created['reference'].startswith('CR-') and created['status'] == 'PENDING'
    assert created['customerId'] == 1 and created['durationMonths'] == 48

    status, client_requests = request(BASE, client1)
    assert status == 200 and any(item['reference'] == created['reference'] for item in client_requests)
    status, other_client_requests = request(BASE, client2)
    assert status == 200 and all(item['reference'] != created['reference'] for item in other_client_requests)
    status, adviser_requests = request(BASE, adviser)
    assert status == 200 and any(item['reference'] == created['reference'] for item in adviser_requests)

    decision_url = f"{BASE}/{created['id']}/decision"
    assert request(decision_url, client1, {'status': 'ACCEPTED', 'reason': 'Eligible'})[0] == 403
    status, decided = request(decision_url, adviser, {'status': 'ACCEPTED', 'reason': 'Eligible'})
    assert status == 200 and decided['status'] == 'ACCEPTED'
    assert decided['decisionReason'] == 'Eligible' and decided['decidedAt']
    assert request(decision_url, adviser, {'status': 'REJECTED', 'reason': 'Changed'})[0] == 409
    assert request(BASE, client1, {'amount': 0, 'durationMonths': 12})[0] == 400
    print('PASS: client submission, reference/status, own-request filtering, adviser decision, denial and validation')
