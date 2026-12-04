# Privacy

AO3 Client is unofficial and is not affiliated with AO3 or OTW.

Search, suggestions, profiles, works, comments and sign-in contact `https://archiveofourown.org` directly. Official file downloads may also use `https://download.archiveofourown.org`; native session cookies are not forwarded to that download host. Passwords are sent over HTTPS and are not saved. Native session cookies are stored locally; native sign-out removes them. The embedded AO3 website and external browsers have separate sign-in sessions. Use the website’s sign-out or Clear website sign-in to clear its cookies. Use website sign-in in reader explicitly copies AO3 cookies into the native client only after a fresh server identity check. This also saves the website user-agent string to keep the imported session consistent. Native sign-out clears the native copy; website sign-out is separate.

Private AO3 bookmark, subscription, history and inbox lists are fetched on request and kept in memory, outside library backups. Account, publishing, collection and comment changes are sent to AO3 when you confirm their controls. Eligible writing fields in native work, chapter, collection, series and comment editors are saved to local recovery files, scoped to the account and editor. This includes privacy choices such as restricted visibility. Credentials, CSRF tokens, guest email addresses and selected uploads are excluded. Other account forms and selected uploads remain in memory. Recovery files are not included in library backups; Storage offers a separate draft export and removal control. Draft exports contain unsent text and are not encrypted. Comments recheck the account, target and available form and obtain a fresh token before posting. A submission with an unknown result is marked for review rather than automatically retried. Password fields are not saved in drafts or navigation history.

Native profile pictures load from AO3 and may follow AO3 image redirects to Amazon S3. AO3 cookies are not sent to S3. Pictures are cached in bounded memory, checked on use after an hour, and retained while a refresh fails. Failed refreshes wait five minutes before retrying. Native sign-out clears the avatar cache; it is not saved to disk. Missing or unavailable images use an initial. An optional local profile picture is cropped and resized and stored in app-private storage for each account. It is never uploaded, remains after sign-out and app updates, and is excluded from library backups. Use AO3 picture removes it.

Original formatting disables JavaScript and external network access by default. Enabling External content allows public HTTPS images, styles, fonts, audio and video to contact their hosts without AO3 session cookies. This choice lasts only for the current reader view. Embedded-player links open in a separate anonymous view with JavaScript, no app bridge and no AO3 access; providers can observe your IP address and playback requests. Save offline with images explicitly downloads HTTPS chapter images from their hosts without AO3 session cookies; it does not load tracking pixels while reading. Missing images remain labelled. Saved images are embedded in the offline copy and included in backups with downloads.

There are no ads, analytics, crash-reporting SDKs or developer-operated servers.

Translation sends chapter text, the selected language and any configured API key to your LibreTranslate provider after consent. Changing providers resets consent. AO3 credentials are excluded. Remote providers require HTTPS; localhost permits HTTP. The provider controls its own retention and privacy practices.

Preferences, imported fonts, translation keys, history, progress, favorites, reading-position bookmarks, private work bookmarks with notes/tags, and downloads are stored locally without additional app-level encryption. Android cloud/device backups are disabled. Desktop data uses Qt's per-user directories.

Exported backups contain library data and optional downloaded text, chapter HTML, work-skin CSS and saved images, but no credentials. They are not encrypted. Imports retain existing downloads and progress. Corrupt files are preserved where possible; recovery may lose recent changes. Offline copies do not refresh automatically.

Removing a download retains history and bookmarks. Clearing Android storage or uninstalling deletes app data. Desktop uninstall retains reading data. Export before clearing data or changing Android signing keys.

The embedded AO3 view runs the official website, including its JavaScript, forms, skins and media. It keeps website cookies, history and cache in app-private storage. Work images or embedded media may contact their hosting services. File uploads use a system picker; only files you choose are provided to the website. It exposes no app bridge or direct access to local files. External links use the browser’s own session and privacy settings.

Report privacy issues through [private security reports](https://github.com/DemonessMari/ao3-client/security/advisories/new). Do not attach credentials, private works or full backups to public issues.

Read aloud sends chapter text to the installed eSpeak NG process on desktop or to an Android system text-to-speech voice advertised as offline. The client does not send this text to an online speech service. Android voice installation is managed by system settings.
