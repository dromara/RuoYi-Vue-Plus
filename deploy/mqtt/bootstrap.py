#!/usr/bin/env python3
"""Provision and verify the GIS MQTT account through the local EMQX 5 Dashboard API."""
import json
import os
import urllib.error
import urllib.parse
import urllib.request
import socket
import struct
import uuid


def mqtt_packet(kind, payload):
    remaining = len(payload)
    encoded = bytearray()
    while True:
        byte = remaining % 128
        remaining //= 128
        encoded.append(byte | (128 if remaining else 0))
        if not remaining:
            return bytes([kind]) + bytes(encoded) + payload


def mqtt_string(value):
    data = value.encode()
    return struct.pack('!H', len(data)) + data


def verify_mqtt_password():
    host = os.environ.get('MQTT_BIND_IP', '127.0.0.1')
    if host in ('0.0.0.0', '::'):
        host = '127.0.0.1'
    port = int(os.environ.get('MQTT_TCP_PORT', '1883'))
    payload = mqtt_string('MQTT') + bytes([4, 0xC2, 0, 10])
    payload += mqtt_string('deploy-check-' + uuid.uuid4().hex[:12])
    payload += mqtt_string(os.environ['MQTT_USERNAME']) + mqtt_string(os.environ['MQTT_PASSWORD'])
    with socket.create_connection((host, port), timeout=10) as connection:
        connection.settimeout(10)
        connection.sendall(mqtt_packet(0x10, payload))
        stream = connection.makefile('rb')
        reply = stream.read(4)
        if reply != b'\x20\x02\x00\x00':
            raise RuntimeError('GIS MQTT 账号连接失败；已存在账号密码不会自动覆盖，请核对用户库')
        subscription = b'\x00\x01' + mqtt_string('$share/gis-access/#') + b'\x01'
        connection.sendall(mqtt_packet(0x82, subscription))
        if stream.read(5) != b'\x90\x03\x00\x01\x01':
            raise RuntimeError('GIS MQTT 共享订阅被拒绝，请核对平台账号 ACL')
        connection.sendall(b'\xe0\x00')


def request(method, path, payload=None, token=None):
    base = 'http://127.0.0.1:' + os.environ.get('MQTT_DASHBOARD_PORT', '18083')
    headers = {'Content-Type': 'application/json'}
    if token:
        headers['Authorization'] = 'Bearer ' + token
    data = None if payload is None else json.dumps(payload).encode()
    req = urllib.request.Request(base + '/api/v5' + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.build_opener(urllib.request.ProxyHandler({})).open(req, timeout=10) as response:
            body = response.read()
            return response.status, json.loads(body) if body else {}
    except urllib.error.HTTPError as exc:
        # Do not include response bodies: servers may echo credential inputs.
        return exc.code, {}


def main():
    status, login = request('POST', '/login', {
        'username': os.environ['MQTT_DASHBOARD_USERNAME'],
        'password': os.environ['MQTT_DASHBOARD_PASSWORD'],
    })
    if status != 200 or 'token' not in login:
        raise RuntimeError('EMQX Dashboard 登录失败；已有数据不会随环境变量修改管理员密码')
    token = login['token']
    auth = '/authentication/password_based%3Abuilt_in_database'
    status, config = request('GET', auth, token=token)
    if status != 200 or not config.get('enable', True):
        raise RuntimeError('EMQX 内置用户库认证未启用，请检查持久化配置；拒绝无认证发布')
    user = os.environ['MQTT_USERNAME']
    path = auth + '/users/' + urllib.parse.quote(user, safe='')
    status, _ = request('GET', path, token=token)
    if status == 404:
        status, _ = request('POST', auth + '/users', {
            'user_id': user, 'password': os.environ['MQTT_PASSWORD'], 'is_superuser': False,
        }, token)
        if status not in (200, 201, 204):
            raise RuntimeError('创建 GIS MQTT 用户失败，HTTP ' + str(status))
    elif status != 200:
        raise RuntimeError('读取 GIS MQTT 用户失败，HTTP ' + str(status))
    verify_mqtt_password()
    print('EMQX 认证和 GIS 账号连接验证通过；已有账号密码/ACL不自动覆盖，请人工管理设备账号。')


if __name__ == '__main__':
    try:
        main()
    except Exception as error:
        raise SystemExit(str(error))
