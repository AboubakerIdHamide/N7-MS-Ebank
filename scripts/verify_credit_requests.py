"""Verify the credit request API using real local Keycloak tokens."""
import json
import time
import urllib.error
import urllib.parse
import urllib.request


BASE = 'http://localhost:9999/credit-service/credit-requests'
SERVICE_BASE = 'http://localhost:9999/credit-service/credit-requests'
NOTIFICATION_BASE = 'http://localhost:9999/notification-service/notifications'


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


def service_token():
    data = urllib.parse.urlencode({
        'grant_type': 'client_credentials', 'client_id': 'ebankbot-service',
        'client_secret': 'local-demo-bot-secret'
    }).encode()
    with urllib.request.urlopen(urllib.request.Request(
            'http://localhost:8080/realms/ebank/protocol/openid-connect/token', data=data), timeout=15) as response:
        return json.load(response)['access_token']


def mcp_call(token_value, payload, session_id=None):
    headers = {
        'Authorization': 'Bearer ' + token_value,
        'Accept': 'application/json, text/event-stream',
        'Content-Type': 'application/json'
    }
    if session_id:
        headers['Mcp-Session-Id'] = session_id
    request = urllib.request.Request('http://localhost:9999/credit-service/mcp', data=json.dumps(payload).encode(), headers=headers)
    with urllib.request.urlopen(request, timeout=15) as response:
        body = response.read().decode()
        session_id = response.headers.get('Mcp-Session-Id', session_id)
        if not body:
            return None, session_id
        line = next((line[5:].strip() for line in body.splitlines()
                     if line.startswith('data:') and line[5:].strip().startswith('{')), body.strip())
        return json.loads(line), session_id


if __name__ == '__main__':
    service_anonymous = request(SERVICE_BASE)[0]
    assert service_anonymous == 401, f'Anonymous service requests must be rejected, got {service_anonymous}'
    gateway_anonymous = request(BASE)[0]
    assert gateway_anonymous == 401, f'Anonymous Gateway requests must be rejected, got {gateway_anonymous}'
    preflight = urllib.request.Request(BASE, method='OPTIONS', headers={
        'Origin': 'http://localhost:4200', 'Access-Control-Request-Method': 'POST',
        'Access-Control-Request-Headers': 'authorization,content-type'
    })
    with urllib.request.urlopen(preflight, timeout=10) as response:
        assert response.headers.get('Access-Control-Allow-Origin') == 'http://localhost:4200'
    client1, client2, adviser = (token(user) for user in ('client1', 'client2', 'adviser'))
    status, linked_state = request(BASE + '/telegram-link', client1)
    assert status == 200 and isinstance(linked_state, bool), ('Telegram link state', status, linked_state)
    telegram_user_id = 777000111
    if not linked_state:
        status, link = request(BASE + '/telegram-link', client1, {})
        assert status == 200 and isinstance(link, dict) and len(link.get('code', '')) == 12, (
            'Telegram link response shape', status, sorted(link) if isinstance(link, dict) else type(link).__name__)
        status, replacement_link = request(BASE + '/telegram-link', client1, {})
        assert status == 200 and replacement_link['code'] != link['code']
        link = replacement_link
        assert request(BASE + '/telegram-link', adviser, {})[0] == 403
    mcp_token = service_token()
    assert request('http://localhost:9999/credit-service/mcp')[0] == 401
    init, session = mcp_call(mcp_token, {
        'jsonrpc': '2.0', 'id': 1, 'method': 'initialize',
        'params': {'protocolVersion': '2025-06-18', 'capabilities': {}, 'clientInfo': {'name': 'credit-check', 'version': '1'}}
    })
    assert 'result' in init, init
    mcp_call(mcp_token, {'jsonrpc': '2.0', 'method': 'notifications/initialized'}, session)
    tools, session = mcp_call(mcp_token, {'jsonrpc': '2.0', 'id': 2, 'method': 'tools/list'}, session)
    tool_names = {tool['name'] for tool in tools['result']['tools']}
    assert {'linkTelegramAccount', 'isTelegramLinked', 'submitCreditRequest', 'getMyCreditRequests'} <= tool_names, tool_names
    if not linked_state:
        linked, session = mcp_call(mcp_token, {'jsonrpc': '2.0', 'id': 3, 'method': 'tools/call', 'params': {
            'name': 'linkTelegramAccount', 'arguments': {'code': link['code'], 'telegramUserId': telegram_user_id}
        }}, session)
        assert not linked['result'].get('isError', False), linked
        reused, session = mcp_call(mcp_token, {'jsonrpc': '2.0', 'id': 4, 'method': 'tools/call', 'params': {
            'name': 'linkTelegramAccount', 'arguments': {'code': link['code'], 'telegramUserId': 777000112}
        }}, session)
        assert reused['result'].get('isError', False), reused
    linked_state, session = mcp_call(mcp_token, {'jsonrpc': '2.0', 'id': 5, 'method': 'tools/call', 'params': {
        'name': 'isTelegramLinked', 'arguments': {'telegramUserId': telegram_user_id}
    }}, session)
    assert 'true' in json.dumps(linked_state).lower(), linked_state
    submitted, session = mcp_call(mcp_token, {'jsonrpc': '2.0', 'id': 6, 'method': 'tools/call', 'params': {
        'name': 'submitCreditRequest', 'arguments': {
            'telegramUserId': telegram_user_id, 'amount': 65000, 'durationMonths': 30
        }
    }}, session)
    assert not submitted['result'].get('isError', False), submitted
    telegram_text = json.dumps(submitted['result'])
    assert 'CR-' in telegram_text and 'PENDING' in telegram_text, submitted
    status, created = request(BASE, client1, {'amount': 120000, 'durationMonths': 48})
    assert status == 201, ('Create request', status)
    assert created['reference'].startswith('CR-') and created['status'] == 'PENDING'
    assert created['customerId'] == 1 and created['durationMonths'] == 48
    tracking, session = mcp_call(mcp_token, {'jsonrpc': '2.0', 'id': 7, 'method': 'tools/call', 'params': {
        'name': 'getMyCreditRequests', 'arguments': {'telegramUserId': telegram_user_id}
    }}, session)
    tracking_text = json.dumps(tracking)
    assert created['reference'] in tracking_text and 'TELEGRAM' in tracking_text and 'PENDING' in tracking_text, tracking

    status, client_requests = request(BASE, client1)
    assert status == 200 and any(item['reference'] == created['reference'] for item in client_requests)
    telegram_request = next((item for item in client_requests
                             if item['channel'] == 'TELEGRAM' and item['amount'] == 65000), None)
    assert telegram_request is not None, client_requests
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
    assert request(BASE + '/dashboard', client1)[0] == 403
    submitted_day = created['submittedAt'][:10]
    status, dashboard = request(BASE + f'/dashboard?from={submitted_day}&to={submitted_day}', adviser)
    assert status == 200 and dashboard['accepted'] >= 1, ('Dashboard metrics', status)
    assert dashboard['averageDecisionHours'] >= 0
    status, empty_dashboard = request(BASE + '/dashboard?from=1900-01-01&to=1900-01-01', adviser)
    assert status == 200 and empty_dashboard == {
        'pending': 0, 'accepted': 0, 'rejected': 0, 'averageDecisionHours': 0
    }
    assert request(BASE + '/dashboard?from=2026-01-02&to=2026-01-01', adviser)[0] == 400
    assert request(NOTIFICATION_BASE, adviser)[0] == 403
    status, telegram_decision = request(f"{BASE}/{telegram_request['id']}/decision", adviser,
                                        {'status': 'REJECTED', 'reason': 'Telegram eligibility check'})
    assert status == 200 and telegram_decision['status'] == 'REJECTED'
    notifications = []
    for _ in range(40):
        status, notifications = request(NOTIFICATION_BASE, client1)
        assert status == 200, ('Client notification API', status)
        matches = [item for item in notifications if item['reference'] == telegram_request['reference']]
        if matches:
            break
        time.sleep(0.25)
    assert len(matches) == 1, ('Decision notification not delivered exactly once', matches)
    notification = matches[0]
    assert notification['status'] == 'REJECTED'
    assert notification['decisionReason'] == 'Telegram eligibility check'
    status, other_notifications = request(NOTIFICATION_BASE, client2)
    assert status == 200 and all(item['reference'] != telegram_request['reference']
                                 for item in other_notifications)
    print('PASS: Telegram/MCP linking and submission, adviser decisions, Kafka notification delivery, ownership and dashboard')
