import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

OUTPUT_DIR = r"c:\Users\91700\Downloads\web to app\play_store_assets"
PNG_DIR = r"c:\Users\91700\Downloads\web to app\png"

os.makedirs(OUTPUT_DIR, exist_ok=True)

# Screenshot configuration for all 10 images from README.md
SCREENSHOTS_CONFIG = [
    {
        "file": "1.png",
        "out_name": "Screenshot_01_Home_Website_To_App.png",
        "badge": "⚡ INSTANT CONVERTER",
        "title": "Website to Android App",
        "subtitle": "Turn any URL into a standalone native Android app in seconds",
        "accent": (99, 102, 241),      # Indigo
        "bg_top": (13, 12, 34),
        "bg_bot": (28, 25, 74)
    },
    {
        "file": "2.png",
        "out_name": "Screenshot_02_App_Creation.png",
        "badge": "🎨 ZERO CODING NEEDED",
        "title": "Easy App Creation",
        "subtitle": "Configure app name, package ID, custom icons & launch splash",
        "accent": (139, 92, 246),     # Violet
        "bg_top": (16, 12, 38),
        "bg_bot": (35, 23, 85)
    },
    {
        "file": "3.png",
        "out_name": "Screenshot_03_App_Customization.png",
        "badge": "⚙️ POWERFUL CONTROLS",
        "title": "Deep Customization",
        "subtitle": "Full control over permissions, navigation bars & browser behavior",
        "accent": (59, 130, 246),     # Blue
        "bg_top": (10, 18, 42),
        "bg_bot": (18, 38, 92)
    },
    {
        "file": "4.png",
        "out_name": "Screenshot_04_Extension_Modules.png",
        "badge": "🧩 EXTENSION SYSTEM",
        "title": "10+ Built-in Modules",
        "subtitle": "Enhance web apps with native tools, media trimmers & script injection",
        "accent": (16, 185, 129),     # Emerald
        "bg_top": (8, 28, 24),
        "bg_bot": (16, 62, 52)
    },
    {
        "file": "5.png",
        "out_name": "Screenshot_05_AI_Assistant.png",
        "badge": "🤖 AI POWERED",
        "title": "Smart AI Assistant",
        "subtitle": "Natural language coding, AI icon generation & live code previews",
        "accent": (217, 70, 239),     # Fuchsia
        "bg_top": (28, 10, 36),
        "bg_bot": (65, 18, 82)
    },
    {
        "file": "6.png",
        "out_name": "Screenshot_06_OneClick_Build.png",
        "badge": "🚀 STANDALONE EXPORT",
        "title": "One-Click APK Build",
        "subtitle": "Compile & package production-ready Android APKs right on your device",
        "accent": (245, 158, 11),     # Amber
        "bg_top": (32, 20, 10),
        "bg_bot": (75, 45, 18)
    },
    {
        "file": "7.png",
        "out_name": "Screenshot_07_Themes_Splash.png",
        "badge": "✨ LUXURY DESIGN",
        "title": "Dynamic Themes & UI",
        "subtitle": "Custom color palettes, dark mode, splash videos & BGM playlists",
        "accent": (244, 63, 94),      # Rose
        "bg_top": (32, 12, 20),
        "bg_bot": (72, 22, 40)
    },
    {
        "file": "8.png",
        "out_name": "Screenshot_08_Privacy_Shields.png",
        "badge": "🛡️ SECURITY & PRIVACY",
        "title": "Built-in AdBlock & Shields",
        "subtitle": "Hosts domain blocking, user-agent spoofing & isolated environments",
        "accent": (6, 182, 212),      # Cyan
        "bg_top": (8, 24, 34),
        "bg_bot": (14, 55, 76)
    },
    {
        "file": "9.png",
        "out_name": "Screenshot_09_Live_Preview.png",
        "badge": "📱 REAL-TIME PREVIEW",
        "title": "Instant Live Preview",
        "subtitle": "Test and interact with your web application before final build",
        "accent": (79, 70, 229),      # Indigo Blue
        "bg_top": (12, 14, 40),
        "bg_bot": (26, 32, 90)
    },
    {
        "file": "10.png",
        "out_name": "Screenshot_10_Cloud_Sync_Pro.png",
        "badge": "☁️ CLOUD SYNC & PRO",
        "title": "Cloud Projects & Backup",
        "subtitle": "Dual distribution, remote config, version updates & analytics",
        "accent": (147, 51, 234),     # Purple
        "bg_top": (22, 10, 38),
        "bg_bot": (52, 20, 92)
    }
]

def load_fonts():
    font_bold_path = "C:/Windows/Fonts/segoeuib.ttf"
    font_reg_path = "C:/Windows/Fonts/segoeui.ttf"
    if not os.path.exists(font_bold_path):
        font_bold_path = "C:/Windows/Fonts/arialbd.ttf"
        font_reg_path = "C:/Windows/Fonts/arial.ttf"
    
    badge_font = ImageFont.truetype(font_bold_path, 32)
    title_font = ImageFont.truetype(font_bold_path, 68)
    sub_font = ImageFont.truetype(font_reg_path, 34)
    return badge_font, title_font, sub_font

def create_gradient(width, height, top_color, bot_color):
    top_r, top_g, top_b = top_color
    bot_r, bot_g, bot_b = bot_color
    
    lines = []
    for y in range(height):
        ratio = y / float(height)
        r = int(top_r + (bot_r - top_r) * ratio)
        g = int(top_g + (bot_g - top_g) * ratio)
        b = int(top_b + (bot_b - top_b) * ratio)
        lines.append((r, g, b))
        
    img = Image.new("RGB", (width, height))
    draw = ImageDraw.Draw(img)
    for y, c in enumerate(lines):
        draw.line([(0, y), (width, y)], fill=c)
    return img

def add_glow(img, center_x, center_y, radius, color):
    glow_overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    glow_draw = ImageDraw.Draw(glow_overlay)
    
    for r in range(radius, 0, -15):
        alpha = int(35 * (1 - (r / radius)))
        glow_draw.ellipse(
            [(center_x - r, center_y - r), (center_x + r, center_y + r)],
            fill=(color[0], color[1], color[2], alpha)
        )
    glow_overlay = glow_overlay.filter(ImageFilter.GaussianBlur(25))
    return Image.alpha_composite(img.convert("RGBA"), glow_overlay)

def render_poster(cfg, badge_font, title_font, sub_font):
    W, H = 1080, 1920
    
    bg = create_gradient(W, H, cfg["bg_top"], cfg["bg_bot"])
    bg = add_glow(bg, W // 2, 450, 450, cfg["accent"])
    bg = add_glow(bg, W - 100, 1600, 350, cfg["accent"])
    
    canvas = bg.convert("RGBA")
    draw = ImageDraw.Draw(canvas)
    
    badge_text = cfg["badge"]
    bbox = badge_font.getbbox(badge_text)
    bw, bh = bbox[2] - bbox[0], bbox[3] - bbox[1]
    
    pill_pad_x = 28
    pill_pad_y = 12
    pill_w = bw + (pill_pad_x * 2)
    pill_h = bh + (pill_pad_y * 2)
    pill_x = (W - pill_w) // 2
    pill_y = 75
    
    accent_rgb = cfg["accent"]
    pill_bg = (accent_rgb[0], accent_rgb[1], accent_rgb[2], 40)
    pill_border = (accent_rgb[0], accent_rgb[1], accent_rgb[2], 180)
    
    draw.rounded_rectangle(
        [(pill_x, pill_y), (pill_x + pill_w, pill_y + pill_h)],
        radius=pill_h // 2,
        fill=pill_bg,
        outline=pill_border,
        width=2
    )
    draw.text((pill_x + pill_pad_x, pill_y + pill_pad_y - 2), badge_text, font=badge_font, fill=(255, 255, 255, 255))
    
    title_text = cfg["title"]
    t_bbox = title_font.getbbox(title_text)
    tw = t_bbox[2] - t_bbox[0]
    tx = (W - tw) // 2
    ty = pill_y + pill_h + 24
    draw.text((tx, ty), title_text, font=title_font, fill=(255, 255, 255, 255))
    
    sub_text = cfg["subtitle"]
    s_bbox = sub_font.getbbox(sub_text)
    sw = s_bbox[2] - s_bbox[0]
    sx = (W - sw) // 2
    sy = ty + (t_bbox[3] - t_bbox[1]) + 20
    draw.text((sx, sy), sub_text, font=sub_font, fill=(203, 213, 225, 240))
    
    src_png_path = os.path.join(PNG_DIR, cfg["file"])
    if os.path.exists(src_png_path):
        screen_img = Image.open(src_png_path).convert("RGBA")
        
        phone_w = 820
        phone_h = 1700
        phone_x = (W - phone_w) // 2
        phone_y = sy + 70
        
        corner_radius = 48
        bezel_thickness = 14
        
        inner_w = phone_w - (bezel_thickness * 2)
        inner_h = phone_h - (bezel_thickness * 2)
        
        screen_resized = screen_img.resize((inner_w, inner_h), Image.Resampling.LANCZOS)
        
        mask = Image.new("L", (inner_w, inner_h), 0)
        mask_draw = ImageDraw.Draw(mask)
        mask_draw.rounded_rectangle([(0, 0), (inner_w, inner_h)], radius=corner_radius - 8, fill=255)
        
        screen_cropped = Image.new("RGBA", (inner_w, inner_h), (0, 0, 0, 0))
        screen_cropped.paste(screen_resized, (0, 0), mask)
        
        shadow = Image.new("RGBA", (phone_w + 80, phone_h + 80), (0, 0, 0, 0))
        shadow_draw = ImageDraw.Draw(shadow)
        shadow_draw.rounded_rectangle(
            [(40, 40), (phone_w + 40, phone_h + 40)],
            radius=corner_radius + 4,
            fill=(0, 0, 0, 160)
        )
        shadow = shadow.filter(ImageFilter.GaussianBlur(30))
        canvas.paste(shadow, (phone_x - 40, phone_y - 40), shadow)
        
        bezel_bg = Image.new("RGBA", (phone_w, phone_h), (0, 0, 0, 0))
        bezel_draw = ImageDraw.Draw(bezel_bg)
        bezel_draw.rounded_rectangle(
            [(0, 0), (phone_w, phone_h)],
            radius=corner_radius,
            fill=(18, 18, 28, 255),
            outline=(accent_rgb[0], accent_rgb[1], accent_rgb[2], 160),
            width=3
        )
        
        punch_w, punch_h = 90, 18
        punch_x = (phone_w - punch_w) // 2
        punch_y = 10
        bezel_draw.rounded_rectangle(
            [(punch_x, punch_y), (punch_x + punch_w, punch_y + punch_h)],
            radius=9,
            fill=(8, 8, 12, 255)
        )
        
        canvas.paste(bezel_bg, (phone_x, phone_y), bezel_bg)
        canvas.paste(screen_cropped, (phone_x + bezel_thickness, phone_y + bezel_thickness), screen_cropped)
        
    return canvas.convert("RGB")

def main():
    badge_font, title_font, sub_font = load_fonts()
    for i, cfg in enumerate(SCREENSHOTS_CONFIG, 1):
        poster = render_poster(cfg, badge_font, title_font, sub_font)
        out = os.path.join(OUTPUT_DIR, cfg["out_name"])
        poster.save(out, "PNG", optimize=True)
        print(f"Rendered {cfg['out_name']}")

if __name__ == "__main__":
    main()
