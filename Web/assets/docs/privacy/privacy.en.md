# Privacy Policy

Last updated: December 26, 2026

This privacy policy applies to **Caelum and its platform editions** (Android, HarmonyOS, Windows desktop, hereinafter
referred to as "the app"), developed and maintained by the project contributors. It explains how the app handles data,
where data is stored, what may be shared, and the rights you have.

Caelum is local first: exams, marks, settings and conversations stay on your device by default. Section 1 explains,
feature by feature, when data may leave the device, including when system backup is enabled.

## 1. Information We Collect

### 1.1 Data Stored on Your Device

The app does **not actively collect** your name, phone number, ID number, contacts, photo library, camera or microphone
content, and it does not use exam marks, conversations or settings to build advertising profiles. It contains no
advertising SDK and no usage analytics SDK.

The following stay in the app's private storage on your device by default:

- exam records, subject marks, exam dates and tags;
- study statistics and AI summaries generated on the device;
- assistant conversations;
- preferences such as theme, language, identity, grade and region;
- the endpoint, model name and model list of any provider you add (the API key is stored separately and encrypted, see
  section 1.5).

### 1.2 Account Sign-In (Android, Optional)

The Android edition offers optional sign-in with Google, GitHub, or an email address and password, backed by Firebase
Authentication. Data is sent only when you choose to sign in:

- **Google sign-in**: the system credential picker obtains an account credential (an ID token) from Google, and the app
  passes it to Firebase to complete sign-in; Firebase stores your email address, display name and avatar URL;
- **GitHub sign-in**: GitHub provides an account credential through OAuth, and Firebase completes sign-in and stores the
  corresponding email address and display name;
- **Email and password sign-in**: your email address is sent to Firebase Authentication, which handles the password
  under its own rules; the app never stores your password.

Signing in does **not** upload your exams, marks, conversations or local settings; they remain on the device. You can
sign out at any time. The account and its credentials are held by Firebase Authentication and the corresponding sign-in
provider (Google or GitHub); to delete the account, contact us through the channels in section 9.

### 1.3 Crash Reports (Android, On by Default, Can Be Turned Off)

The Android edition uses Firebase Crashlytics to collect crash reports, which is enabled by
default. You can turn it off at any time in Settings > Privacy. When enabled, reports may include:

- crash stack traces and error details;
- device model, operating system version, app version and build type;
- other device information Firebase processes under its own rules.

Crash reports do **not** include exam marks, conversations, account passwords or email addresses. Debug builds never
upload crash data.

### 1.4 Push Notifications (Android, On by Default, Can Be Turned Off)

The Android edition uses Firebase Cloud Messaging (FCM) to receive exam reminders and app announcements. To receive
pushes, the app asks for the notification permission at launch, registers a push token with Google and subscribes the
device to the `caelum_updates` broadcast topic; Google may associate registration details such as device model and OS
version with that token.

Push titles and bodies are supplied by the sender and may name an exam, an exam identifier or a conversation identifier
so the app can open the right screen; the app itself does not put mark details or chat content into push text, and the
wording is decided by the sender. The "assistant reply finished" notification is created locally by the app and never
uses the network.

You can turn push notifications off in Settings > General, or revoke the notification permission in system settings.
Turning them off unsubscribes the device from the broadcast topic.

### 1.5 AI Study Assistant (Android and Windows, Optional)

The app offers an optional AI study assistant. Data is sent to the model provider you choose only when you actively send
a message or generate a summary. The transmitted content includes:

- **conversation messages**: the most recent 20 messages in the current conversation;
- **system prompt**: describes the assistant's role, tone and how it should answer;
- **exam context**: your identity (student/teacher/parent), grade, region (on Android, this may be filled from section
  1.6), selected subjects, exam count, average mark and best rank, per-subject averages, and the name, date, total mark,
  full mark and rank of the 8 most recent exams;
- **current exam details**: when the conversation is linked to an exam, its name, date, subject marks, full marks, rank
  and historical averages;
- **web search (Android only)**: if you enable search and the selected model supports it, the provider searches the web
  using the conversation and returns cited sources to the app.

That data is handled by the model provider you choose under its own privacy policy and terms. The Android edition offers
presets for LongCat, Doubao, Zhipu GLM, Qwen, DeepSeek, Xiaomi MiMo and Kimi, and accepts any OpenAI-compatible endpoint
you type in, including one you host yourself.

How the API key is stored:

- **Android**: encrypted with EncryptedSharedPreferences under a key derived from the Android Keystore, and the file is
  excluded from system cloud backup and device transfer;
- **Windows**: encrypted with the current Windows user's credentials using DPAPI and kept only on this device.

The API key is sent only to the model endpoint you configured, for authentication; it is not sent anywhere else.

The API key is never written to the database, shipped with the app, or sent to the developers. You can delete it in
Settings. Stopping use of the assistant, or removing the configured provider, stops these transmissions.

If you enter an endpoint on your own network, conversation data goes only to that endpoint; the app may request the
local network access permission to reach it. Remote and self-hosted endpoints should use HTTPS, and the app blocks plain
HTTP by default.

### 1.6 Location (Android, Optional)

When you tap "Use location" in Settings to fill in your region, the app requests approximate location, reads the
system's last known network location, and uses the system geocoder to turn it into a city name. Coordinates are not
stored or sent to the developers; only the city you confirm is saved in your local settings.

The system geocoder may be provided by the device's system vendor (for example, Google) and is governed by that
provider's own policy. You can deny the permission at any time and type a region manually.

### 1.7 System Backup (Android)

The Android edition allows system backup. If system backup (such as Google cloud backup) or device-to-device transfer is enabled on your device, your on-device data, including exams, settings and conversations, may be uploaded to your cloud account's backup. The encrypted file that stores the API key is excluded, so you must enter the key again after a restore.

You can turn backup or device transfer off for the app in system settings. To delete the copy held in the backup, use the backup settings in your system or cloud service.

### 1.8 Permissions and Device Capabilities

- **Network**: assistant requests, account sign-in, crash reports and push notifications;
- **Notifications**: push notifications and assistant reply alerts;
- **Biometrics**: on-device unlock and share verification only; biometric data never leaves the device, and the app
  neither reads nor stores fingerprints or face data;
- **Approximate location**: only for the region field described in section 1.6;
- **Local network**: only to reach a model service you host yourself;
- **Foreground service**: briefly while an assistant reply is generated in the background.

The app does not request camera, microphone, contacts, photo library or SMS permissions.

### 1.9 Manual Export and Sharing

When you share a report, image or text from the app, the content goes to the system share target you choose, such as a
messaging app, email or a print service. Sharing is initiated by you, and the recipient handles the data under its own
policy.

### 1.10 Third-Party Components and Services

Each platform edition is built mainly on open-source technologies and contains no advertising SDK or usage analytics SDK. Some
features rely on third-party services:

- **Android**: Google Firebase (Authentication, Crashlytics, Cloud Messaging, App Check / Play Integrity), Google or
  GitHub account sign-in, and the model provider you choose;
- **Windows**: WinUI 3 and open-source dependencies, with no advertising or analytics components; the AI assistant uses
  the model provider you choose;
- **HarmonyOS**: ArkTS and native system capabilities, subject to the policies of Huawei and its system services.

The data is processed by the relevant provider under its own privacy policy. For example, see
the [Google Privacy Policy](https://policies.google.com/privacy),
the [Firebase Privacy and Security](https://firebase.google.com/support/privacy) statement, and
the [GitHub Privacy Statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).

The Android edition also uses Firebase App Check (Play Integrity) to protect its backend services; during verification,
Google may process information about the app installation and device integrity.

## 2. How Information Is Used

1. On-device data is used only to run the app's features, calculate statistics and display the interface;
2. Account information is used only to sign you in and to show your name and avatar;
3. Crash reports are used only to locate and fix defects;
4. Push tokens and the broadcast topic are used only to send exam reminders and app announcements;
5. AI assistant data is used only to produce the answer you asked for; whether the provider retains the data, and for
   how long, is set by its own policy;
6. We will **never sell, rent, or distribute** any of your personal data.

## 3. Information Storage and Security

1. Exams, marks, settings and conversations are stored by default in the app's private directory on your device;
   clearing app data or uninstalling the app deletes them;
2. The developers do **not** remotely access or retrieve any data on your local device;
3. The API key is stored encrypted and excluded from system backup;
4. System backup, AI requests, account sign-in and push notifications rely on the network and third-party services, and
   therefore carry corresponding security risks; please keep local backups of your data;
5. Open-source software cannot be absolutely secure, so please assess the risks and take appropriate protective
   measures.

## 4. Information Sharing and Disclosure

We will not share your information except in the following cases:

1. When you actively use an optional feature listed in section 1, the necessary data is provided to the service provider
   required to deliver that feature;
2. You explicitly make it public yourself (for example, content you submit publicly in a GitHub Issue);
3. It is required by law or requested by public authorities through legal procedures;
4. It involves third-party components or services the project depends on, whose behavior is governed by their own terms
   and privacy rules.

## 5. Your Rights

- Access, modify, export and delete all of your app data on your device; clearing app data or uninstalling the app
  deletes the local content;
- Turn off crash reports in Settings > Privacy;
- Turn off push notifications in Settings > General, or revoke the notification permission in system settings;
- Sign out of your account at any time;
- Delete the saved AI assistant API key;
- Deny the location or local network permission;
- Turn off cloud backup and device transfer in system settings;
- Raise privacy questions by opening an Issue in the project's GitHub repository.

## 6. Children's Privacy

The app is designed for students, and we do not knowingly collect personal information from minors. Minors should use
the app with the knowledge and company of a guardian; account sign-in and the AI assistant should be used under a
guardian's guidance. If you believe a minor's personal information has been submitted through the app, please open a
GitHub Issue to request its removal, and it will be deleted promptly.

## 7. Third Parties and External Links

No platform edition of the app contains built-in advertising. The project's code repository and documentation are hosted
on GitHub, and visiting the GitHub website is governed by GitHub's own privacy policy; when you use the AI assistant,
data processing between you and the model provider is governed by that provider's own policy.

## 8. Changes to This Policy

This privacy policy may be updated as the open-source project evolves. Updated versions are published together with the
project repository, and you can visit the repository to read the latest version. Continued use of the app constitutes
acceptance of the updated privacy policy.

## 9. Contact Us

If you have any questions, suggestions, or requests regarding this privacy policy, you are welcome to reach us through
the following channels:

- [GitHub Repository](https://github.com/Melendez1209/Caelum)
- [Open an Issue](https://github.com/Melendez1209/Caelum/issues)
