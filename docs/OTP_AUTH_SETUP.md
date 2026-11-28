# Email & Mobile OTP Authentication — University Demo Setup

AI TestPro uses **one** verification method per login: **Continue with Email** or **Continue with Mobile Number**.  
OTPs are 6 digits, expire in **5 minutes**, allow **3** wrong attempts, and can be resent after **60 seconds**. Codes are hashed in MySQL and **never shown in the UI or application logs**.

## 1. MySQL

Use the existing `ai_testpro` database. Flyway applies:

- `V28` phone + `otp_challenges`
- `V29` shared email across Tester/Developer portals (optional)
- `V30` `sms_outbox` audit
- `V31` `email_verified`, `last_login_at`, OTP max attempts = 3

Existing users and projects are preserved.

## 2. Environment variables (PowerShell)

```powershell
cd C:\Users\dines\Projects\ai-testpro
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
$env:SECURITY_ENABLED = "true"
$env:AI_PROVIDER = "builtin"

# Real email OTP (Gmail App Password recommended)
$env:MAIL_MODE = "smtp"
$env:MAIL_HOST = "smtp.gmail.com"
$env:MAIL_PORT = "587"
$env:MAIL_USERNAME = "your@gmail.com"
$env:MAIL_PASSWORD = "your-16-char-app-password"
$env:MAIL_FROM = "your@gmail.com"

# Real SMS OTP (Twilio)
$env:TWILIO_ACCOUNT_SID = "ACxxxxxxxx"
$env:TWILIO_AUTH_TOKEN = "xxxxxxxx"
$env:TWILIO_FROM_NUMBER = "+1xxxxxxxxxx"
```

### Gmail App Password

1. Google Account → Security → 2-Step Verification → App passwords  
2. Create a mail app password and set `MAIL_PASSWORD` to it  

### Twilio

1. https://www.twilio.com/try-twilio  
2. Copy Account SID, Auth Token, and a Twilio From number (`TWILIO_FROM_NUMBER`, e.g. `+1xxxxxxxxxx`)  
3. Trial accounts can only SMS **verified** destination numbers (+49 / +91 OK once verified)  
4. Trial SMS bodies must use Twilio’s predefined templates. AI TestPro auto-falls back to `sms_2fa` and verifies the code Twilio delivers. After upgrade, custom OTP text is used automatically.

## 3. Run

```powershell
# Terminal 1
mvn -pl backend spring-boot:run

# Terminal 2
mvn -pl desktop exec:java
```

## 4. Demo flow

1. Choose **Tester** or **Developer** (role comes from MySQL; cannot be switched at login).  
2. **Continue with Email** → email/username + password → **Send Email OTP** → enter code from inbox.  
3. Or **Continue with Mobile Number** → country (+91 / +49 / …) + number + password → **Send SMS OTP** → enter code from phone.  
4. Successful verify opens the matching dashboard.  

Signup requires unique email + unique mobile; choose Email or SMS OTP to activate the account.

## 5. REST APIs

| Method | Path | Notes |
|--------|------|--------|
| POST | `/api/auth/signup` | body includes `channel`: `EMAIL` or `SMS` |
| POST | `/api/auth/login` | body includes `channel`; OTP sent automatically |
| POST | `/api/auth/otp/resend` | 60s cooldown |
| POST | `/api/auth/otp/verify` | issues Bearer session; sets verified + `last_login_at` |

## 6. Tests

```powershell
$env:DB_PASSWORD = "your_mysql_password"
mvn -pl backend test
```
