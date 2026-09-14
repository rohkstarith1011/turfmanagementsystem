import os
from PIL import Image, ImageDraw

uploads_dir = os.path.abspath("uploads/facilities")
os.makedirs(uploads_dir, exist_ok=True)

def create_turf_image(filename, title, subtitle, bg_top=(20, 70, 40), bg_bottom=(10, 45, 25), has_night_lighting=False):
    width, height = 800, 500
    img = Image.new("RGB", (width, height))
    draw = ImageDraw.Draw(img)

    # Gradient background
    for y in range(height):
        r = int(bg_top[0] + (bg_bottom[0] - bg_top[0]) * (y / height))
        g = int(bg_top[1] + (bg_bottom[1] - bg_top[1]) * (y / height))
        b = int(bg_top[2] + (bg_bottom[2] - bg_top[2]) * (y / height))
        draw.line([(0, y), (width, y)], fill=(r, g, b))

    # Turf pattern strips
    strip_width = 40
    for i in range(0, width, strip_width * 2):
        overlay = Image.new("RGBA", (strip_width, height), (255, 255, 255, 12))
        img.paste(Image.blend(img.crop((i, 0, min(i+strip_width, width), height)), Image.new("RGB", (min(strip_width, width-i), height), (30, 90, 50)), 0.15), (i, 0))

    # Field markings (white lines)
    line_color = (240, 248, 255)
    margin = 40
    draw.rectangle([margin, margin, width - margin, height - margin], outline=line_color, width=3)
    # Center line
    draw.line([(width // 2, margin), (width // 2, height - margin)], fill=line_color, width=3)
    # Center circle
    draw.ellipse([(width // 2 - 60, height // 2 - 60), (width // 2 + 60, height // 2 + 60)], outline=line_color, width=3)
    # Penalty boxes
    draw.rectangle([margin, height // 2 - 80, margin + 100, height // 2 + 80], outline=line_color, width=3)
    draw.rectangle([width - margin - 100, height // 2 - 80, width - margin, height // 2 + 80], outline=line_color, width=3)

    if has_night_lighting:
        # Floodlight glow effects in corners
        for cx, cy in [(margin, margin), (width - margin, margin), (margin, height - margin), (width - margin, height - margin)]:
            for radius in range(80, 0, -10):
                draw.ellipse([(cx - radius, cy - radius), (cx + radius, cy + radius)], outline=(255, 255, 200), width=2)

    # Header Card Overlay for Title and Branding
    card_margin_x = 100
    card_y = height - 120
    draw.rectangle([card_margin_x, card_y, width - card_margin_x, height - 30], fill=(11, 19, 43), outline=(199, 240, 0), width=2)

    # Draw Title & Subtitle text
    draw.text((width // 2, card_y + 25), title, fill=(255, 255, 255), anchor="mm")
    draw.text((width // 2, card_y + 55), subtitle, fill=(199, 240, 0), anchor="mm")

    # Corner Badge
    draw.rectangle([width - 170, 20, width - 20, 50], fill=(18, 59, 93), outline=(199, 240, 0), width=1)
    draw.text((width - 95, 35), "TURFMANAGER AI", fill=(255, 255, 255), anchor="mm")

    filepath = os.path.join(uploads_dir, filename)
    img.save(filepath, "JPEG", quality=92)
    print(f"Generated: {filepath} ({os.path.getsize(filepath)} bytes)")

create_turf_image("fac909967_main_turf.jpg", "DEMO SPORTS ARENA", "Primary FIFA-Grade 7-a-Side Astroturf • Indiranagar", bg_top=(24, 85, 48), bg_bottom=(12, 50, 28))
create_turf_image("fac909967_night_arena.jpg", "DEMO SPORTS ARENA (NIGHT)", "High-Intensity LED Floodlit Match Arena", bg_top=(15, 40, 35), bg_bottom=(8, 20, 22), has_night_lighting=True)
create_turf_image("koramangala_champions.jpg", "KORAMANGALA CHAMPIONS TURF", "Multi-Sport Synthetic Pitch & Box Cricket Arena", bg_top=(28, 92, 55), bg_bottom=(14, 55, 32))
create_turf_image("hsr_premier.jpg", "HSR LAYOUT PREMIER ARENA", "Professional Court with Premium Cushioning", bg_top=(32, 100, 60), bg_bottom=(16, 60, 35))
