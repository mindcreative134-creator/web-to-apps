import smtplib
import os
from email.mime.text import MIMEText
from email.mime.multipart import MIMEMultipart
from app.config import get_settings

settings = get_settings()

class EmailService:
    @staticmethod
    def send_verification_email(to_email: str, code: str) -> bool:
        """
        Sends a verification email with a 6-digit code.
        If SMTP is not configured or fails, logs code to console as fallback.
        """
        subject = "WebToApp Account Verification Code"
        body = f"Your WebToApp verification code is: {code}\n\nPlease enter this code in the app to complete your verification or password reset.\nThis code is valid for 15 minutes."
        
        smtp_server = os.getenv("SMTP_HOST") or os.getenv("SMTP_SERVER") or settings.SMTP_HOST
        smtp_port_raw = os.getenv("SMTP_PORT", str(settings.SMTP_PORT))
        try:
            smtp_port = int(smtp_port_raw)
        except ValueError:
            smtp_port = 587
            
        smtp_user = os.getenv("SMTP_USER") or settings.SMTP_USER
        smtp_pass = os.getenv("SMTP_PASSWORD") or os.getenv("SMTP_PASS") or settings.SMTP_PASSWORD
        
        # Check if dummy / placeholder / not configured
        is_dummy = (
            not smtp_server or 
            not smtp_user or 
            "your-email" in smtp_user or 
            not smtp_pass or 
            "your-" in smtp_pass or
            "16-char" in smtp_pass
        )
        
        if is_dummy:
            print("\n" + "=" * 50)
            print("[EmailService - MOCK / CONSOLE MODE]")
            print(f"To: {to_email}")
            print(f"Verification Code: >>> {code} <<<")
            print("Notice: To send real emails, configure real SMTP_USER and SMTP_PASSWORD in server/.env")
            print("=" * 50 + "\n")
            return True

        try:
            msg = MIMEMultipart('alternative')
            msg['From'] = f"WebToApp <{smtp_user}>"
            msg['To'] = to_email
            msg['Subject'] = subject

            html_body = f"""
            <!DOCTYPE html>
            <html>
            <head><meta charset="utf-8"></head>
            <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f8fafc; margin: 0; padding: 20px;">
                <div style="max-width: 540px; margin: 0 auto; background: #ffffff; border-radius: 12px; border: 1px solid #e2e8f0; overflow: hidden; box-shadow: 0 4px 6px -1px rgba(0,0,0,0.05);">
                    <div style="background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%); padding: 24px; text-align: center;">
                        <h1 style="color: #ffffff; margin: 0; font-size: 24px; font-weight: 700;">WebToApp</h1>
                        <p style="color: #e0e7ff; margin: 6px 0 0 0; font-size: 14px;">Security Verification</p>
                    </div>
                    <div style="padding: 30px 24px;">
                        <p style="color: #334155; font-size: 15px; margin: 0 0 16px 0;">Hello,</p>
                        <p style="color: #475569; font-size: 14px; line-height: 1.6; margin: 0 0 24px 0;">
                            Use the following 6-digit verification code to complete your request:
                        </p>
                        <div style="text-align: center; margin: 28px 0;">
                            <span style="display: inline-block; font-size: 32px; font-weight: 800; letter-spacing: 8px; color: #4f46e5; background: #eef2ff; padding: 14px 28px; border-radius: 8px; border: 1px dashed #6366f1;">
                                {code}
                            </span>
                        </div>
                        <p style="color: #64748b; font-size: 13px; line-height: 1.5; margin: 20px 0 0 0;">
                            This code is valid for <strong>15 minutes</strong>. If you did not request this, you can safely ignore this email.
                        </p>
                    </div>
                    <div style="background: #f8fafc; border-top: 1px solid #f1f5f9; padding: 16px; text-align: center;">
                        <p style="color: #94a3b8; font-size: 12px; margin: 0;">&copy; WebToApp. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """
            
            msg.attach(MIMEText(body, 'plain'))
            msg.attach(MIMEText(html_body, 'html'))

            server = smtplib.SMTP(smtp_server, smtp_port, timeout=15)
            server.starttls()
            server.login(smtp_user, smtp_pass)
            server.send_message(msg)
            server.quit()
            print(f"[EmailService] [OK] Verification code email sent successfully to {to_email}")
            return True
        except Exception as e:
            print(f"[EmailService] [WARN] Failed to send email via SMTP to {to_email}: {e}")
            print(f"[EmailService] [FALLBACK] Console Code for {to_email}: >>> {code} <<<")
            return True

email_service = EmailService()
