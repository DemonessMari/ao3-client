import importlib.util
from pathlib import Path
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location('mail_inbox', Path(__file__).parents[1] / 'resources/mail_inbox.py')
mail = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mail)

class MailTest(unittest.TestCase):
    def test_listing_uses_read_only_folder_and_peek(self):
        calls = []
        class Inbox:
            def __init__(self, *args, **kwargs):
                self.tls = kwargs['ssl_context']
            def login(self, *args):
                calls.append('login')
            def select(self, folder, readonly=False):
                self.assert_readonly = readonly
                calls.append((folder, readonly))
                return 'OK', [b'1']
            def response(self, name):
                return name, [b'12345']
            def fetch(self, number, fields):
                calls.append(fields)
                return 'OK', [(b'1 (UID 42 BODY[HEADER.FIELDS (SUBJECT FROM DATE)] {70}', b'Subject: Update\r\nFrom: Writer <writer@example.org>\r\n\r\n'), b')']
            def logout(self):
                calls.append('logout')
        with patch.object(mail, 'BoundedIMAP', Inbox):
            result = mail.read({'host': 'imap.example.org', 'user': 'reader', 'password': 'fixture-only', 'folder': 'AO3 Updates'})
        self.assertEqual('42', result['entries'][0]['uid'])
        self.assertIn(('"AO3 Updates"', True), calls)
        self.assertIn('(UID BODY.PEEK[HEADER.FIELDS (SUBJECT FROM DATE)])', calls)
        self.assertEqual('logout', calls[-1])

    def test_multipart_prefers_html_and_ignores_attachment(self):
        from email.message import EmailMessage
        value = EmailMessage()
        value.set_content('Plain')
        value.add_alternative('<p>HTML</p>', subtype='html')
        value.add_attachment(b'private attachment', maintype='text', subtype='plain', filename='notes.txt')
        self.assertIn('<p>HTML</p>', mail.content(value))
        self.assertNotIn('private attachment', mail.content(value))
        self.assertNotIn('Plain', mail.content(value))

    def test_invalid_endpoints_and_oversized_literals_are_rejected(self):
        with self.assertRaises(ValueError):
            mail.read({'host': 'server\r\nLOGOUT'})
        connection = mail.BoundedIMAP.__new__(mail.BoundedIMAP)
        with self.assertRaises(ValueError):
            connection.read(2 * mail.LIMIT + 1)

if __name__ == '__main__':
    unittest.main()
