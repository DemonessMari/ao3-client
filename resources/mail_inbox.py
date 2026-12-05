"""Read-only IMAP adapter. Credentials arrive on stdin and are never persisted."""
import email
import email.policy
import imaplib
import json
import re
import ssl
import sys

LIMIT = 1024 * 1024

def content(message, depth=0):
    if depth > 20 or message.get_content_disposition() == 'attachment':
        return ''
    if message.is_multipart():
        children = list(message.iter_parts())[:100]
        if message.get_content_subtype() == 'alternative':
            return next((value for item in reversed(children) if (value := content(item, depth + 1))), '')
        return '\n'.join(content(item, depth + 1) for item in children)[:LIMIT]
    from html import escape
    if message.get_content_type() == 'text/html':
        return str(message.get_content())[:LIMIT]
    if message.get_content_type() == 'text/plain':
        return '<p>' + escape(str(message.get_content())[:LIMIT]).replace('\n', '<br>') + '</p>'
    return ''

def literals(response):
    return b''.join(item[1] for item in response if isinstance(item, tuple) and isinstance(item[1], bytes))

class BoundedIMAP(imaplib.IMAP4_SSL):
    def read(self, size):
        if size > 2 * LIMIT:
            raise ValueError("Response exceeds mail size limit")
        return super().read(size)

def read(request):
    host = request.get('host', '').strip()
    if not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9.-]{0,252}', host):
        raise ValueError('Invalid host')
    folder = request.get('folder', 'INBOX') or 'INBOX'
    if len(folder) > 256 or any(c in folder for c in '\r\n'):
        raise ValueError('Invalid folder')
    connection = BoundedIMAP(host, 993, ssl_context=ssl.create_default_context(), timeout=15)
    try:
        connection.login(request['user'], request['password'])
        status, counts = connection.select('"' + folder.replace("\\", "\\\\").replace('"', '\\"') + '"', readonly=True)
        if status != 'OK':
            raise ValueError('Folder unavailable')
        validity = connection.response('UIDVALIDITY')[1]
        validity = validity[0].decode() if validity and validity[0] else ''
        uid = str(request.get('uid', ''))
        if uid:
            if not validity or validity != str(request.get('validity', '')):
                raise ValueError('Mailbox changed. Refresh first')
            if not uid.isdecimal():
                raise ValueError('Invalid message')
            status, response = connection.uid('fetch', uid, '(RFC822.SIZE)')
            sizes = re.findall(rb'RFC822.SIZE (\d+)', b' '.join(x for x in response if isinstance(x, bytes)))
            if status != 'OK' or not sizes or int(sizes[0]) > LIMIT:
                raise ValueError('Message exceeds 1 MB or is unavailable')
            status, response = connection.uid('fetch', uid, '(BODY.PEEK[]<0.1048577>)')
            raw = literals(response)
            if status != 'OK' or len(raw) > LIMIT:
                raise ValueError('Message exceeds 1 MB or is unavailable')
            message = email.message_from_bytes(raw, policy=email.policy.default)
            return {'subject': str(message.get('Subject', '')), 'html': content(message)}
        count = int(counts[0])
        result = []
        for number in range(count, max(0, count - 50), -1):
            status, response = connection.fetch(str(number), '(UID BODY.PEEK[HEADER.FIELDS (SUBJECT FROM DATE)])')
            raw = literals(response)
            if status != 'OK' or len(raw) > 65536:
                continue
            metadata = b' '.join(item[0] for item in response if isinstance(item, tuple))
            uid = re.search(rb'UID (\d+)', metadata)
            if uid is None:
                continue
            message = email.message_from_bytes(raw, policy=email.policy.default)
            result.append({'uid': uid[1].decode(), 'subject': str(message.get('Subject', ''))[:500], 'from': str(message.get('From', ''))[:500], 'date': str(message.get('Date', ''))[:100]})
        return {'entries': result, 'validity': validity}
    finally:
        try:
            connection.logout()
        except Exception:
            pass

if __name__ == '__main__':
    try:
        request = json.loads(sys.stdin.buffer.readline(65537))
        print(json.dumps(read(request), ensure_ascii=True))
    except imaplib.IMAP4.error:
        print(json.dumps({'error': 'Sign-in or folder access failed. Check whether your provider requires an app password or another sign-in method.'}))
    except Exception:
        print(json.dumps({'error': 'Mail could not load. Check the server, folder and connection. Messages larger than 1 MB are not loaded.'}))
