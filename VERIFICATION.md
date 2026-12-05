# 3.4.0 verification

- 72 Android release checks passed, including local-image rendering/recovery/export, posting protection, inbox counts/duplicates/account separation/scheduling/throttling, logout cleanup and six phone-layout configurations.
- All eight final desktop test suites passed (40.30 seconds); native tools include 35 passing checks.
- Reviewed compact settings and large-text account screenshots. Layout fixtures cover compact, standard, landscape, large-text and illustrated-skin layouts.
- Earlier CI exposed three plain-JVM logout failures from unavailable Android notification services. Cleanup now tolerates absent services; the affected ClientState tests are included in the passing release run. The corrected CI run is 47531547692; its final status is recorded with release evidence.
- Release signatures, hashes, desktop installation and published assets are checked during packaging.
- Android installation remains manual. This pass did not prove physical-device background timing, live notification delivery, an OTW payment or every AO3 account write. Notifications use fixture-verified server headings; Android scheduling may be delayed.
- Local image imports make bounded still-image copies, are preserved in local drafts/HTML exports and are not uploaded. AO3 posting requires hosted HTTPS URLs. Remote editor images remain placeholders. Recommendations and new social features remain deferred.

# Verification

## 3.3.1

2026-12-05: this UI patch separates news into dated, bounded article previews and page controls; full posts open individually. It increases button/menu/list spacing, adds the missing Settings cogwheel, removes the mail setup explanation and shortens repeated save status text. News grouping follows the official AO3 `admin_posts` article markup.

All 27 affected Android content/layout checks passed, including six phone layouts covering narrow screens, large text, landscape and the illustrated skin. Eight final content/navigation checks passed after the list-position correction, including returning to the top on Next. All eight desktop suites passed; the native content/tool suite passed 33 checks. Captured phone and desktop news layouts were reviewed. Release lint reports zero errors, 65 warnings and three hints. Android version code is 55, retaining the existing signing identity.

GitHub verification for implementation commit `6353aa4` is recorded at https://github.com/DemonessMari/ao3-client/actions/runs/47523749356 . The final Android list-position correction was checked locally with the eight focused tests. Package signatures, checksums and desktop installation are verified before publication.

No background notification service, inbox count badge or recommendation/social service was added. External donations retain the browser handoff; no payment was submitted or verified end to end. Existing live-workflow coverage limits still apply.

## 3.3.0

2026-12-05: this release adds local Writing workspaces, structured native article/profile content and images, a News destination, saved public AO3 tag feeds and an inbox menu with standard IMAP, isolated webmail and an external mail-app action. Recovered posting text requires confirmation before replacement. Image access remains separate from permission for remote styles, fonts and media; native images honor vision adjustments.

The full Android run completed with 267 passed and two skipped. Fourteen final focused checks passed after the recovery protection and mail changes, covering MIME parsing, feed validation, image pixels/vision modes, native page structure, local writing recovery and the new screens. The existing phone-layout matrix produced 138 screenshots; the new Writing, News, Following and Mail layouts were also captured and reviewed. Release lint has zero errors; its remaining warnings include dependency/version suggestions, KTX suggestions and the intentional JavaScript-enabled isolated webmail view. Android version code is 54, and the APK retains the previous signing identity.

All eight desktop suites passed, including functional navigation/layout, recovered-draft protection, image rendering/adjustments, mail parsing, installer/launcher behavior and isolated web views. The native content/tool suite passed 32 checks. Writing, News and Mail desktop layouts were captured and reviewed. Packages are checked for versions, signatures, checksums and desktop startup before publication.

A live public news request returned HTTP 429; no retry was made. Live mail authentication was not tested with personal credentials. The native mail viewer uses password/app-password IMAP over verified TLS on port 993; OAuth-only accounts and incompatible local bridges require webmail or an external client. Provider authentication is not universal. The phone APK is supplied for manual installation. Existing limits for live account writes, role-specific website workflows, translation availability and long-session battery behavior remain.

## 3.2.1

2026-12-05: this patch changes interface symbols and expanders only. Sepia, notes, original formatting, previews, Library, work management and sign-ups have distinct icons. Theme selectors display their icons; Library uses the same symbol on Home and in navigation. Settings reset and translation restoration use restore symbols, while file exports use download. Account and server-form expanders use chevrons.

All 21 affected Android checks passed, including theme selection and searchable account choices. Visual checks advance theme animations explicitly. The final translation-icon adjustment passed seven focused icon checks. Release lint has zero errors, 51 warnings and two hints. All 29 desktop native-tool checks passed, and the 3.2.1 application starts in an isolated profile. GitHub run 47468918500 passed both jobs for commit 6bf4df7; the subsequent icon-only context/navigation adjustments were checked locally. Android version code is 53, retaining the existing signing identity.

Account, storage and reader behavior are unchanged. The production-workflow coverage limits recorded for 3.2.0 still apply.

## 3.2.0

2026-12-05: final menu review adds a framed reading preview, missing filter/reader/browser icons, distinct account and publishing actions, correct export and destructive-action symbols, expansion chevrons, consistent bookmark checkbox gaps and desktop font-removal confirmation. Equivalent destinations retain shared icons. Work subscription commands recheck AO3 before submitting. The desktop packager replaces an existing output link instead of writing through it; a regression check preserved the existing downloaded archive and produced a regular output file.

The full Android suite passed 251 tests with two opt-in live tests skipped. After the final icon correction, all 18 focused icon/UI checks passed. Release lint has zero errors (51 warnings and two hints, primarily dependency/API recommendations). All seven local desktop suites passed. Both GitHub verification jobs passed for implementation commit bc06bc2, run 47464655514.

The release-signed Android APK upgraded the connected phone from rc.36/code 51 to 3.2.0/code 52 without uninstalling. A live check confirmed the retained native session, two distinct 20-result searches, readable chapter text, download-format retrieval and five comments. Isolated offline-backup recovery preserved chapter text, a favorite, bookmark and reading position. Temporary test data and the separate checker were removed. The desktop live account check decoded and rendered the AO3 profile picture without account writes. Physical-phone screenshots confirm the preview frame and revised account controls. The desktop installation in ~/Applications/ao3-client matches the final build and passes an isolated startup check; existing app data is retained.

Coverage limits: these checks do not prove every role-specific AO3 write, third-party translation availability, or hours-long battery behavior. Website verification and unsupported site interactions remain website workflows. No public comments, kudos or subscription changes were submitted for this release.

## 3.2.0-rc.36

2026-12-05: opening a recent read from Home now preserves Home as the reader's return destination. It previously returned to Library, which caused the apparent alternate Home layout. The simulated Home screenshots match before reading, after returning from the reader and after returning from Search. Card headers use the full card width, keeping the favorite at the top-right independently of left/right/footer artwork. Artwork-corner checks also verify favorite toggling does not open the work.

Profile pictures in website links, Library filters, image vision and alignment controls have icons. Distinct glyphs cover history/later, filtering/adjustment, assignments/claims, invitations/inbox, co-creators/profile, work/position bookmarks, reading appearance/settings and light/dark presets. Desktop combo icons follow palette changes.

Skin contrast calculations use a bounded shared cache. Skin drawing only resolves images used by each canvas, displays existing cached images immediately, and avoids background decoding work when all required images are cached. Physical-phone frame times remain unmeasured.

Focused Android tests cover navigation, themed card corners, icon meaning and existing skin contrast rules. Simulated visual tests advance animations explicitly. All 27 native-tool test results pass. Android lint has no errors. Both GitHub verification jobs pass for implementation commit 1672f57 (run 47421230038). Signed Android artifacts retain the existing release identity with version code 51; alignment, privacy/notices assets and exclusion of test frameworks verify. The desktop installation in ~/Applications/ao3-client matches the tested build and passes isolated startup from /tmp. No app data was cleared. The phone was disconnected, so physical-device acceptance remains pending. This remains a prerelease.

## 3.2.0-rc.35

2026-12-04: account actions, website links, server forms, navigation, clipboard and utility commands have action icons. Typographic size controls retain their letter labels. Mobile library favorites sit beside each work title; desktop favorites have a separate selected-title row. Favorite toggling keeps its local state and does not open the work.

Image vision modes include Protanomaly, Protanopia, Deuteranomaly, Deuteranopia, Tritanomaly, Tritanopia, Achromatopsia contrast and Photophobia dimming, alongside Original, Grayscale and Inverted. The six condition-specific color transforms use AOSP-derived LMS correction/error redistribution in linear RGB, generated from one source for both editions. Legacy red/green and blue/yellow settings map to their new named choices. Default images retain their original styling. License and adaptation notices are included in both distributions.

Focused Android tests cover icon coverage, correction matrices, legacy settings and narrow-screen favorite placement/interaction. All 26 native-tool test results pass. The rendered-reader check verifies a color transform while retaining work styles, tables and navigation. Android lint has no errors. Both signed Android artifacts retain the release signing identity, with version code 50; APK alignment, bundled privacy text and exclusion of test frameworks verify. The desktop installation in ~/Applications/ao3-client matches the tested build and passes isolated startup from /tmp. No app data was cleared. The phone was disconnected, so physical-device acceptance remains pending. This remains a prerelease.

## 3.2.0-rc.34

2026-12-04: both editions add private work bookmarks with tags, notes and optional offline copies; metadata travels in library backups. Reading-position bookmarks remain separate. Local-picture import accepts device-supported formats, including WebP, with a square crop preview. Appearance adds high contrast, reduced page-turn motion, and image brightness, contrast and color separation controls. Desktop AO3 tools are grouped, hover underlines follow text, and closed menus no longer retain pointer highlights. Checkbox spacing and action icons are updated.

70 focused Android checks pass across comments, requests, local pictures, library/backup behavior, formatting, storage and UI consistency. They include WebP decoding, crop Cancel/Save, and retaining local notes when an optional download fails. Android lint has no errors, 49 warnings and two hints. All 25 native-tool test results and nine focused desktop functional scenarios pass. The final formatted-reader rendering check verifies the image color transformation, preserved work styles/tables, chapter navigation, font changes and the corrected 24-pixel top margin.

Native comments explicitly request expanded threads; fixtures cover the previously hidden empty placeholder. AO3 returned HTTP 429 on the live comment request, so live retrieval remains unverified. No production account submissions were made.

The signed APK and app bundle use version code 49 and the existing release signing identity. APK alignment, bundled privacy text and exclusion of test framework classes verify. Final desktop and Android binaries contain the corrected image-filter layout. The desktop installation in ~/Applications/ao3-client matches the build and passes isolated startup from /tmp. No app data was cleared. The phone was disconnected, so this version has not been installed or accepted on the physical device. This remains a prerelease.

## 3.2.0-rc.33

2026-12-04: action icons distinguish subscription directions and local/AO3 bookmarks. Report abuse has a warning icon. Both editions support account-scoped, device-only profile pictures. Mobile fixes cover system-navigation insets, pagination alignment, labeled toggles, Account Back navigation, group headings, disabled choices, dialog spacing, menu text scaling and card decorations. Removing an imported font or local reading bookmark requires confirmation. Redundant interface notes were removed.

Official downloads accept the main AO3 host and its download host. Redirects are bounded, must retain the work and format, and cannot downgrade HTTPS or escape the allowed hosts. Native cookies are excluded from the download host. Native and website download links recognize the official download host.

All seven local desktop suites pass, including 81 functional and 24 native-tool checks. Android passes 238 offline tests; two optional live checks are skipped. Lint reports no errors, 47 warnings and two hints. Six phone configurations cover 138 screen states without reported text clipping or viewport failures. Test classes run in separate processes to isolate simulator state. Both GitHub jobs pass for implementation commit 32c9135.

The signed APK and app bundle verify with the RC32 signing identity, Android version code 48. APK 16 KB alignment and bundled privacy text verify; release DEX files contain no test framework classes.

Physical POCO verification covers an update over RC32 with native sign-in, Neos Nebula, the imported interface font, library data and page 9/15 preserved. Local-picture import, app restart persistence and return to the original AO3 picture pass; generated image files were removed. A live HTML download saved successfully and its 16,908 bytes contained the chapter content; the generated download was removed after validation. Screenshots confirm the distinct action icons, bottom safe area, cleaned reader menus and removed website footer. There are 123 baseline and 31 follow-up screenshots in local audit evidence, excluded from the repository.

The desktop installation in ~/Applications/ao3-client matches the tested build and passes startup from /tmp with isolated settings and data. No app data was cleared during either update. No production account submissions were made.

The embedded website presented AO3's human-verification page, so full embedded-page acceptance remains pending. The phone's system Downloads shortcut intermittently failed to load; its device-storage provider worked. Context-dependent guest/moderation flows remain source-reviewed rather than live-submitted. This remains a prerelease.

## 3.2.0-rc.32

2026-12-03: Android storage actions and menu actions use outlined skin-aware controls, with aligned labels and trailing icons. Home has an outlined entry to a dedicated help screen instead of an expanding text block. Slow requests have a delayed bottom status row with an accessible Cancel icon. Refreshed and restored native cookies use browser-format request headers instead of RFC 2965 metadata. The cookie-header regression reproduced before the fix; tests now verify both refreshed cookies and migration of the old saved representation. This fixes a possible cause of lost remembered sign-in; the reported update/logout still requires physical-device acceptance.

Android passes 220 tests, with two optional live checks skipped. Lint reports no errors, 47 warnings and 2 hints. The six phone configurations cover 126 screen states, including Help navigation and delayed request cancellation. Action-label alignment, guest-kudos geometry and disabled behavior pass; Nebula reading menus, request status and large-text Help renders were inspected.

All seven local desktop suites pass. No Linux functionality changes in this version. The installed binary matches the build and passes isolated startup. Signed APK and app bundle signatures match RC31, Android version code 47; APK 16 KB alignment and bundled privacy text verify, with no test framework classes in release DEX files.

No production account writes were submitted. Physical-device acceptance, live provider/account behavior and extended reading sessions remain pending. This remains a prerelease.

## 3.2.0-rc.31

2026-12-03: avatar caching, action icons, offline-copy updates and storage controls, local writing recovery, and shared rate-limit cooldowns. Recovered comments retain the selected pseud; unavailable choices require reselection. Offline updates refresh work metadata without removing reading data, and backups preserve the original saved date.

Both GitHub jobs pass for implementation commit 5b52564. All seven local desktop suites pass, including 78 functional and 22 native-tool checks. Android passes 218 offline tests with two optional live checks skipped; release lint reports no errors, 47 warnings and 2 hints. Tests cover warm avatar reuse across Settings navigation, request sharing and retry delays, account isolation, canceled queued reads, numeric and HTTP-date cooldowns, draft recreation and uncertain submissions, fresh comment tokens, pseud recovery, confirmed storage deletion, accessible favorite controls and backup migration. Six simulated phone configurations cover 114 screen states; phone-width storage and large-text library renders were inspected.

Signed APK and app bundle signatures verify with the RC30 signing identity, Android version code 46. APK 16 KB alignment verifies, bundled privacy text matches the source, and release DEX files contain no test framework classes. The desktop installation in ~/Applications/ao3-client matches the tested binary and passes isolated startup from /tmp.

No production account writes are used for testing. Physical-device acceptance, live provider/account behavior and extended reading sessions remain pending. This remains a prerelease.

## 3.2.0-rc.30

2026-11-29: native authoring adds quotes, rules, alignment, direction, image placeholders and metadata, nested lists, subscript/superscript and supported formatted paste. Help, contextual documentation, policies, news/RSS and public contact/report forms have native navigation. Native news comments and account-verified spreadsheet export saving are added. A Back navigation race now discards stale native-tools results.

The implementation was audited against otwcode/otwarchive commit 452391b648f2fb06b55c36133812449747634504, including TinyMCE configuration, public contact controllers/views, challenge participant/assignment/matching views and news RSS. New fixtures and controlled-network tests cover fresh public-form tokens, guest permissions, validation/redirects, role choices, export identity, byte preservation and formatting round trips. No production messages, reports or account changes are submitted by these tests.

All seven desktop suites pass on GitHub, including 18 native-tool/editor checks. The local desktop build passes the same 18 checks; the installed executable matches that build and passes isolated startup. Android passes 199 offline tests, with two optional live checks skipped, including six phone configurations and 114 screen states. Release lint reports no errors, 48 warnings and 2 hints. Interactive editor coverage includes undo, image metadata entry and saving, and switching modes. The dialog-input check uses a 320 dp simulated width to avoid Robolectric issue 8460, reproduced separately with standard Material components.

Optional live searches returned distinct real results and a readable chapter. The public-help check caught an incorrect FAQ menu path, which was corrected to the official `/faq` route in both editions. Further public-page requests encountered HTTP 429 and were stopped; live help/contact acceptance remains pending.

Physical-device acceptance, production account writes and extended reading sessions remain pending. Browser verification and external provider authentication remain website workflows; staff/admin tools are outside scope. This remains a prerelease.

## 3.2.0-rc.29

2026-11-28: mobile profile pictures use circular clipping and center cropping independently of skin corner shapes. Language and translation fields have labels above their borders. Desktop editable selectors leave their internal text editor unframed and inherit the outer selector's font and palette; filter fields have a 32 px minimum height. The offline/suggestions note is removed.

A rectangular bitmap under a cut-corner theme checks the avatar mask and center crop. The desktop regression check verifies the language editor has no inner frame, fits inside its selector and still accepts typed language codes. The rendered filter panel was inspected. All seven desktop suites pass, and the installed binary matches the build and passes isolated startup.

Android passes 187 offline tests, including the bitmap cropping regression, with one optional live test skipped. Physical-phone acceptance, production account writes and long-session testing remain pending. This remains a prerelease.

## 3.2.0-rc.28

2026-11-27: full Android activity simulations cover compact (320×640), standard/light (390×844), landscape (780×360), large text (360×740 at 1.8×), Nebula (360×780 at 1.15×) and Nebula landscape (780×360 at 1.3×). Each checks 19 screen states, including search results after scrolling, settings/account bottoms, profile, native editor, reader menu, fullscreen and text-only reading. Fixtures replace network requests and reject form submissions.

The checks exposed low-contrast default text on dark backgrounds, clipped avatar initials at large font sizes, inconsistent navigation label space, a decorative banner consuming landscape height, and search controls leaving almost no result viewport. These are corrected. Search controls now scroll with results; short landscape hides decorative header banners. Fullscreen is entered through its actual menu action, and notes/exit bounds are checked for overlap. Text clipping, body-text contrast and available scroll height are checked automatically; rendered screenshots are inspected separately.

Physical-device acceptance, authenticated writes and long-session testing remain separate from this simulated-layout coverage.

## 3.2.0-rc.27

2026-11-27: reading-menu commands use consistent rows, including guest kudos, account actions and translation. Work details separate metadata from actions; account and website navigation use matching rows. Desktop Series belongs to the action group, toolbars wrap, and repeated checkbox labels were removed.

Fullscreen notes and exit controls share a non-overlapping header row. Header, page and footer use the reading surface; arrows replace outlined footer buttons. Pagination subtracts measured footer height and page padding rather than a fixed reserve. Text-only mode reclaims the footer space. The native visual editor follows input skin colors, borders, corners, padding and scaled typography.

All seven desktop suites pass, including 72 functional and 11 native-tool/editor checks. Android passes 180 offline tests, with one optional live test skipped. Focused rendering and interaction checks cover fullscreen control bounds, navigation callbacks, guest-kudos row geometry and disabled behavior, and input skin colors/font scaling. Page-height tests cover visible, hidden and larger footers. Phone-width and desktop renders were inspected. Release lint reports no errors.

The desktop install matches the tested build and passes isolated startup from `/tmp`. APK/AAB signatures, previous APK signer and 16 KB alignment verify; Android version code is 42. No production account writes were submitted. Physical-phone acceptance remains pending because no device is connected.

## 3.2.0-rc.26

2026-11-25: work text, summaries and notes have native visual editors on both editions. They support inline formatting, headings, links, flat lists, undo/redo and HTML mode. Formatting exports semantic HTML. Unedited source stays unchanged, and unsupported tables, images, nested lists and custom styles remain in HTML mode. Editing does not run site scripts or fetch images.

Desktop: all seven suites pass, including 72 functional and 11 native-tool/editor checks. Visual formatting, mode switching, source preservation and keyboard shortcuts are tested; the rendered editor was inspected. The installed binary matches the build and passes isolated startup from `/tmp`.

Android: 176 offline tests pass, with one optional live test skipped. Five editor-model tests and a native-selection/toolbar rendering test cover partial formatting/link changes, paragraph/list output, blank lines, undo/redo, HTML mode, font binding and unsupported HTML. The phone-width render was inspected. Release lint has zero errors, 43 warnings and 2 hints. APK/AAB signatures, signer continuity, version code 41 and 16 KB alignment verify.

No production work was posted or edited during testing. Physical-phone acceptance remains pending because no device is connected. Advanced HTML stays available through source editing; the visual editor does not reproduce every feature of AO3’s website editor.

## 3.2.0-rc.25

2026-11-25: both editions add native server-form tools for publishing and chapters, collections/challenges, invitations, related works/gifts, account security, pseud images/deletion/transfer, official skins and supported bulk actions. Authoring uses plain text/HTML with a sanitized formatted preview. Supported nested sections are decoded as data without executing site scripts. Tag feeds are native. Original formatting optionally loads external styles and audio/video; embedded players are separate anonymous views.

All seven desktop suites pass, including 72 functional and nine native-tool checks. The authoring layout was rendered and inspected; a single-form visibility defect was corrected. The installed desktop binary matches the tested build and starts from `/tmp` with isolated app data.

A read-only authenticated check verified live work, collection, password, email, username and pseud editors, plus drafts, bulk-work, invitations and collection lists. Empty account lists offered no actions. No production changes were submitted. A broken standalone AO3 series-creation route was excluded; series can be created through the work editor.

Android passes 170 offline tests with one optional live test skipped. Tests cover fresh tokens, preview and bulk transitions, nested sections, draft history, password clearing, bounded image uploads, anonymous resource requests, cookie-policy restoration and formatted-content backup/restore. A sanitizer whitespace regression was corrected.

Physical-phone installation and acceptance remain pending because no device is connected. Production writes, role-specific workflows, provider playback and long reading sessions remain unverified. The website rich-text editor and unsupported JavaScript-only interactions remain website workflows. This is a prerelease, not a claim of exhaustive website or device coverage.

## 3.2.0-rc.24

2026-11-24: both editions add native AO3 preferences, profile title/biography editing, pseud creation/editing, block/mute management, media/fandom directories, series/external bookmark creation, and bookmark editing/deletion by bookmark record ID. Routes and fields were checked against official otwarchive forms, helpers and controllers. Unblock/unmute use member confirmation routes. Online native lists and comments honor AO3’s numeric-user mute visibility rule; story content cannot supply that rule.

Account forms use server-supplied options and fresh CSRF tokens, preserve untouched concurrent changes, reject conflicting edits, keep unsubmitted drafts in memory, and clear private form state on sign-out. Unknown/staff controls and actions in user content are excluded. Uncertain writes are not retried automatically. Large Android option lists are searchable.

All six desktop suites pass, including 71 functional checks. The desktop profile editor and fandom directory were rendered and inspected. The installed binary matches the build and starts from `/tmp` with isolated application data; existing reading data is preserved.

A read-only check with the saved native session parsed the live profile (2 fields), preferences (25), new pseud (3) and external bookmark (14) forms, and verified pseud, blocked-user, muted-user and media lists. No account writes were submitted during this check, and private form values/list entries were not recorded.

Android passes 150 offline tests; the optional live test is skipped. Fixtures and controlled network tests cover fresh forms, repeated fields, conflicting edits, drafts, sign-out, uncertain writes and trusted mute rules. A Compose UI test verifies searching a large option list and submitting its underlying server value. Release lint reports zero errors, 40 warnings and two hints. APK/AAB signatures verify; the APK retains the previous signer, passes 16 KB alignment and excludes test classes.

Physical-phone installation and visual/accessibility/rotation/Back checks remain pending because no device is connected. New production account writes and role-specific workflows remain unverified. Publishing, collections/challenges, account security, icon uploads, pseud deletion/merging and bulk bookmark management remain website workflows. See FEATURES.md for the remaining coverage gaps.

## Previous releases

2026-11-23: desktop and Android 3.2.0-rc.14 (Android code 29).

- Desktop: Arch Linux, Qt 6.12.0, glibc 2.44. All five CTest suites pass: content, functional, launcher, WebEngine rendering and installer. The native skin preview was rendered and inspected. Builds use one compilation job.
- Android: 112 tests pass with live networking enabled. Two searches returned distinct sets of 20 works, and a work opened with readable chapter content. The standard offline suite passes 111 tests and skips the live test. Lint reports zero errors and 33 warnings, primarily style and dependency suggestions.
- Release APK and AAB signatures verify. The APK uses the previous release signer, has 16 KB alignment, and contains the canonical privacy and website-session assets. Imported test fonts are excluded.
- A read-only check confirmed the saved desktop native session, a live work bookmark form and native bookmark, subscription and inbox lists. No account writes were performed. The check used a temporary cookie copy and recorded no private list contents.
- Controlled tests cover ordered series lists, owned account forms, fresh tokens, inbox record IDs, account changes, comment edit drafts, permission controls, uncertain writes without retries and rejection of controls embedded in user content. Volume keys can be reversed or returned to system volume independently.
- Native skins accept versions 1 and 2, reject unknown fields and unsafe ranges, enforce color contrast, and preserve imported fonts. Desktop checks verify that applying a scale twice does not compound it and resetting restores button styles and font sizes. Menus retain their platform shape.
- Desktop packaging and installation checks verify the installed binary against the build, resolve libraries and the launcher, and start from outside the source directory with isolated app data. The install lives under `~/Applications/ao3-client`; updating it preserves reading data.

Still pending: physical-phone rendering and installation, accessibility, large fonts, rotation, Back, file pickers, page turns, restart/offline recovery and extended memory/battery checks; production account writes and role-specific workflows. No phone was connected during this pass.

The earlier phone-wide 404 report has not been reproduced or established as resolved. Current desktop authenticated requests and Android-backend public searches/reading succeed; that does not establish the cause or status on the phone.

Full native website parity remains incomplete. Publishing, collections/challenges, account security tools, icon uploads, pseud merging/deletion and bulk bookmark management use the embedded AO3 website. Original formatting supports sanitized chapter HTML and available inline work skins; embedded audio/video and external style resources remain unsupported. See [feature coverage](FEATURES.md). Keep releases marked prerelease until device acceptance passes.

## Unreleased source after rc.14

2026-11-23: six desktop suites pass, including 59 functional checks and a rendered original-formatting view above 2 MB. A narrow-layout regression introduced by the new controls was corrected. A test crash from mismatched compiled window layouts no longer occurs after a consistent rebuild.

Android: 118 unit tests pass, one live test is skipped in the offline run, and the separate live test passes with two distinct 20-work searches and a readable chapter. Lint has zero errors, 35 warnings and two hints. Controlled tests cover formatted-content persistence, backup retention, HTML sanitization, image embedding and single-request bulk inbox changes. No production account writes were performed.

The connected phone was on rc.10 and was updated successfully to the verified signed rc.14 APK, code 29, retaining app data. The new source changes are not installed or published. A temporary, signed instrumentation helper also passed read-only public requests on the physical phone: two distinct searches returned 20 works each, reading returned one chapter, and download-format and comments pages responded. The copied session was signed out, so authenticated actions and visual acceptance remain pending. The helper was removed afterward. Evidence is in the ignored `.codex-attachments/ao3-next-verification` folder.


## 3.2.0-rc.15

2026-11-23: all six desktop suites pass after the component-skin changes. The new editor check verifies five tabs, draft preview updates and Cancel without applying; its rendered layout was inspected. Component tests cover separate palettes, corners and spacing, repeated application without size accumulation, restoration, cross-platform JSON and invalid rules. A stale style pointer exposed by the mobile-layout test was replaced with a tracked pointer; the complete suite now passes with style replacement.

Android release: 120 tests pass, one live test is skipped; lint has zero errors, 37 warnings and two hints. APK and AAB signatures verify, and the APK passes 16 KB alignment checks. Android version code 30 uses the existing release signer. Component rendering on the physical phone still requires visual acceptance; automated tests do not establish that.

Native skin version 3 adds independent button, input, card and header rules without CSS injection. Older versions remain supported. Remaining release checks are authenticated writes, device accessibility/rotation/Back/file-pickers, external media/work-skin assets and long reading sessions. Keep this release marked prerelease.

The desktop installation in `~/Applications/ao3-client` matches the tested binary and passes an isolated startup check from `/tmp`. The connected phone reports rc.15/code 30 after an in-place update. Existing app data was retained. Release downloads live in `~/Downloads`; the desktop archive includes a complete example component skin.


## 3.2.0-rc.18

2026-11-24: all six desktop suites pass, including a regression for nested header/input palettes and rendering of both bundled neos adaptations. Rendered community themes and the editor were inspected; the editor fits all component rows at the tested size and retains scrolling for smaller screens. Native component rules are applied after stylesheet refresh, with parents before children.

Android: 122 tests pass and one live test is skipped; release lint has zero errors, 37 warnings and two hints. Regression tests verify reading changes preserve the complete custom interface skin and persist the independent reading-color choice across restart. APK and AAB signatures verify. Both bundled designs, original author credit, MIT license and adaptation notes are packaged offline.

Skin editor inheritance rows now align text and switches with explicit spacing; wrapping action/chip rows have vertical gaps. The editor uses neutral component geometry outside its draft preview. Fic-card padding is applied once. The neos variants retain supported upstream geometry and surfaces, with documented contrast adjustments and unsupported website features.

Phone visual acceptance and rc.18 installation are pending: no device was connected during this pass. Physical layout, large fonts, rotation and long-session checks remain separate from automated validation.

The desktop installation in `~/Applications/ao3-client` matches the tested rc.18 binary and passes an isolated startup check from `/tmp`; existing application data is retained.


## 3.2.0-rc.19

2026-11-24: native skin version 4 adds embedded PNG/JPEG assets, background and overlay layers, and a reserved header banner in both editions. Assets are bounded by file size, dimensions, count and decoded cache size. Images are painted beneath controls without receiving input or fetching remote resources. Decoration opacity is bounded across stacked layers to preserve text contrast; reading content retains its plain reading surface.

Desktop regression checks cover the bundled Neos Nebula skin, image/credit round trips, rejected remote images and invalid layer fields, native rendering, button interaction, editor preservation, repeat application and banner removal. The rendered editor and example were inspected. All six desktop suites pass with the final stacked-opacity adjustment. The installed desktop binary matches the build and passes isolated startup from /tmp, retaining existing app data.

Android: 125 tests pass and one live-network test is skipped. Release lint reports zero errors and 39 warnings. APK and AAB signatures verify and the APK passes 16 KB alignment checks. The portable example and image licenses are included. Android version code is 34.

The example combines a Bryan Goff photograph under the Unsplash License, an unmodified OpenMoji star by Vanessa Boutzikoudi under CC BY-SA 4.0, and the credited neos component adaptation under MIT. Source and license details are included in the portable skin and package. No upstream Stargazer CSS was copied.

Physical-phone installation and visual acceptance remain pending: no device was connected during this pass. Automated checks do not establish physical layout, rotation, file-picker handling or long-session memory behavior. Remaining website-parity and authenticated-write limits above still apply.


## 3.2.0-rc.20

2026-11-24: all six desktop suites pass. Added checks verify the full title remains on one line, the window reaches 900/1100/1440 logical-pixel widths, search stays centered, and navigation belongs to the header. The header check also passes with QT_FONT_DPI=144. Rendered wide and narrow Neos Nebula layouts were inspected.

A synthetic wide avatar verifies center cropping across the circular account button, corner clipping and click handling. A solid image verifies background-cover rendering reaches all four corners of a larger target. Existing checks cover skin import/export, old versions, banner spacing, repeated application and reset. These checks use local test images, not server profile-picture availability.

Removed redundant image/inheritance explanations and decorative source headings, and shortened bundled skin names. Credits, licenses, controls and validation errors remain. Home no longer has an extra outer frame, flat navigation remains flat under custom skins and uses an underline on hover/focus without changing text contrast, and fill-area image controls no longer offer ignored sizes/offsets.

Physical-phone visual acceptance remains pending. Android also uses background-cover fill and edge-to-edge profile-picture cropping. Full website parity and authenticated-write acceptance remain incomplete.


## 3.2.0-rc.21

2026-11-24: all six desktop suites pass, including minimum window-edge spacing and a regression for account avatars becoming oval under large button padding. Header controls retain their outer insets with zero-padding skins; account avatars keep a square, scaled size independently of ordinary button padding.

A three-minute automated reader run completed 890 navigation operations across scrolling/book modes and six chapters. Peak resident memory was 103,304 KiB; median memory after warm-up grew by 60 KiB. Saved offline text and reading position were restored after recreating the reader. This short automated run does not establish hours-long reading, battery behavior or physical-device acceptance.

Read-only live desktop checks confirmed the saved native session, account lists and a bookmark form. The actual account image was fetched and rendered. A specifically authorized temporary private bookmark was created, verified, deleted and confirmed absent, using production account methods with fresh forms. No public comments or kudos were submitted. Account details, images and cookie copies are excluded from the repository and release artifacts.

Android: 127 tests pass and one live-network test is skipped in the standard release suite; lint reports zero errors and 39 warnings. The separate live test passed two distinct 20-work searches and opened a readable chapter. New tests cover backup providers opening away from the UI thread, stream closure, round-trip data and recovery after provider errors. Import confirmation survives recreation; reader export propagates cancellation without an error message.

Physical-phone visual, rotation, Back, accessibility and extended-session checks remain pending. Full native website parity remains incomplete; website-only tools remain in the embedded site.

## Android 3.2.0-rc.22

2026-11-24: rendered Android regression tests reproduced the dark strip above skinned input backgrounds. Input fill, outline and floating-label cutout now use the same Material container rather than a border around the whole field. Supporting text stays outside the outline.

All 131 offline Android tests pass; one live-network test is skipped. The four new rendered tests cover blue and rose skins, both text-value APIs, empty and filled focus states, custom/default/zero border widths, square/rounded corners, floating labels and supporting text. Editing checks verify typing, replacing a selection and caret placement. Robolectric renders on Android API 34; these checks do not establish physical-device visual acceptance.

This update changes Android only. Linux remains on 3.2.0-rc.21. Existing physical-phone and website-parity limitations still apply.

## 3.2.0-rc.23

2026-11-24: both editions add dedicated people, tag and bookmark searches and native AO3 history deletion/clearing. Request fields and result structures were checked against the official otwcode/otwarchive search forms, bookmark blurbs and readings controller/views. Public bookmark searches retain distinct entries and notes for the same work. Tag results choose the corresponding work-search field.

All six desktop suites pass, including 68 functional checks. Rendered desktop forms/results were inspected. Android passes 140 offline tests; one live test is skipped. New fixtures check separate bookmark notes, series/external/deleted items, query encoding, correct pagination, unsubmitted drafts, spoofed links/forms inside user content, account ownership and reading-record IDs. Controlled network tests verify fresh tokens, GET/POST order, clear-history confirmation forms, error responses and no automatic retry after an uncertain write.

No real history was deleted or cleared. Live acceptance of the new searches/actions is pending: AO3 returned HTTP 403/429 during read-only checks. Physical-phone visual and extended-session acceptance remain pending. Full native website parity remains incomplete.

Verification runs on branch pushes and pull requests; publishing a tag no longer repeats the same checks. The Android test runtime is cached and fetched with checksum verification and bounded retries for transient dependency-download failures.
