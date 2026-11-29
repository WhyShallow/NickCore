from PIL import Image, ImageDraw, ImageFont, ImageFilter


W, H = 1200, 630
SCALE = 2


def font(size, bold=False):
    path = (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
        if bold
        else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    )
    return ImageFont.truetype(path, size)


def rounded(draw, box, radius, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def pixel_person(draw, x, y, scale=1):
    skin = (210, 166, 126)
    skin_shadow = (181, 137, 105)
    hair = (48, 43, 54)
    teal = (52, 198, 210)
    teal_dark = (25, 145, 158)
    navy = (25, 32, 48)
    edge = (12, 18, 31)

    def rect(px, py, pw, ph, color):
        draw.rectangle(
            (x + px * scale, y + py * scale,
             x + (px + pw) * scale, y + (py + ph) * scale),
            fill=color,
        )

    # Shadow
    draw.ellipse((x - 36 * scale, y + 250 * scale, x + 180 * scale, y + 280 * scale),
                 fill=(8, 15, 28, 180))

    # Legs
    rect(38, 184, 44, 66, navy)
    rect(82, 184, 44, 66, navy)
    rect(35, 242, 50, 18, edge)
    rect(79, 242, 50, 18, edge)

    # Torso
    rect(22, 104, 120, 88, teal)
    rect(22, 104, 120, 16, teal_dark)
    rect(70, 104, 24, 88, (41, 174, 188))

    # Arms
    rect(4, 112, 26, 92, teal_dark)
    rect(134, 112, 26, 92, teal_dark)
    rect(4, 196, 26, 20, skin)
    rect(134, 196, 26, 20, skin)

    # Neck
    rect(58, 90, 48, 24, skin_shadow)

    # Head
    rect(40, 26, 84, 72, skin)
    rect(40, 26, 84, 18, hair)
    rect(40, 44, 16, 18, hair)
    rect(108, 44, 16, 18, hair)
    rect(48, 26, 68, 10, (67, 59, 70))

    # Face
    rect(58, 55, 10, 9, (43, 56, 69))
    rect(96, 55, 10, 9, (43, 56, 69))
    rect(68, 79, 28, 5, skin_shadow)


base = Image.new("RGBA", (W * SCALE, H * SCALE), (10, 16, 28, 255))
draw = ImageDraw.Draw(base)

# Large background glow
glow = Image.new("RGBA", base.size, (0, 0, 0, 0))
gd = ImageDraw.Draw(glow)
gd.ellipse((760 * SCALE, -180 * SCALE, 1260 * SCALE, 320 * SCALE),
           fill=(38, 194, 210, 85))
gd.ellipse((560 * SCALE, 330 * SCALE, 1050 * SCALE, 820 * SCALE),
           fill=(44, 111, 206, 42))
glow = glow.filter(ImageFilter.GaussianBlur(70 * SCALE))
base.alpha_composite(glow)
draw = ImageDraw.Draw(base)

# Subtle grid
for px in range(0, W, 36):
    draw.line((px * SCALE, 0, px * SCALE, H * SCALE),
              fill=(96, 140, 174, 20), width=1 * SCALE)
for py in range(0, H, 36):
    draw.line((0, py * SCALE, W * SCALE, py * SCALE),
              fill=(96, 140, 174, 20), width=1 * SCALE)

# Floating decorative blocks
blocks = [
    (872, 92, 54, (51, 206, 218)),
    (938, 64, 38, (38, 166, 181)),
    (1002, 118, 44, (75, 124, 231)),
    (1080, 88, 30, (45, 83, 157)),
    (782, 168, 28, (45, 194, 205)),
]
for bx, by, bs, color in blocks:
    bx *= SCALE
    by *= SCALE
    bs *= SCALE
    draw.polygon([(bx, by), (bx + bs, by - bs // 2),
                  (bx + bs * 2, by), (bx + bs, by + bs // 2)],
                 fill=tuple((*color, 80)))
    draw.polygon([(bx, by), (bx + bs, by + bs // 2),
                  (bx + bs, by + bs + bs // 2), (bx, by + bs)],
                 fill=tuple((*color, 150)))
    draw.polygon([(bx + bs, by + bs // 2),
                  (bx + bs * 2, by),
                  (bx + bs * 2, by + bs),
                  (bx + bs, by + bs + bs // 2)],
                 fill=tuple((max(color[0] - 24, 0),
                             max(color[1] - 24, 0),
                             max(color[2] - 24, 0), 150)))

# Left accent line
draw.rectangle((55 * SCALE, 58 * SCALE, 61 * SCALE, 566 * SCALE),
               fill=(52, 198, 210, 255))

# Title
draw.text((96 * SCALE, 64 * SCALE), "NickCore",
          font=font(76 * SCALE, bold=True), fill=(245, 249, 255, 255),
          stroke_width=1 * SCALE, stroke_fill=(245, 249, 255, 255))

draw.text((101 * SCALE, 153 * SCALE),
          "A LIGHTWEIGHT & PERSISTENT NICKNAME SYSTEM",
          font=font(22 * SCALE, bold=True), fill=(99, 213, 222, 255))

# Command card
rounded(draw, (96 * SCALE, 220 * SCALE, 650 * SCALE, 308 * SCALE),
        18 * SCALE, (17, 26, 43, 245),
        (71, 103, 130, 255), 2 * SCALE)
draw.text((124 * SCALE, 245 * SCALE), "/nick",
          font=font(30 * SCALE, bold=True), fill=(52, 198, 210, 255))
draw.text((213 * SCALE, 245 * SCALE), "Steve",
          font=font(30 * SCALE), fill=(245, 249, 255, 255))
draw.text((315 * SCALE, 245 * SCALE), "Shallow",
          font=font(30 * SCALE, bold=True), fill=(124, 224, 214, 255),
          stroke_width=1 * SCALE, stroke_fill=(124, 224, 214, 255))

# Feature chips
chips = [
    ("UUID SAVED", 96),
    ("SPACES", 296),
    ("OFFLINE SUPPORT", 447),
]
for index, (label, x) in enumerate(chips):
    rounded(draw, (x * SCALE, 330 * SCALE, (x + (155 if index != 2 else 188)) * SCALE,
                   372 * SCALE),
            20 * SCALE, (25, 38, 58, 255),
            (54, 91, 113, 255), 1 * SCALE)
    draw.text(((x + 16) * SCALE, 342 * SCALE), label,
              font=font(15 * SCALE, bold=True),
              fill=(181, 211, 220, 255))

# Description
draw.text((101 * SCALE, 402 * SCALE),
          "Change names. Preserve real identities.",
          font=font(28 * SCALE, bold=True), fill=(236, 242, 248, 255))
draw.text((101 * SCALE, 446 * SCALE),
          "Online or offline • Adventure components • SQLite",
          font=font(21 * SCALE), fill=(154, 174, 193, 255))

# Footer
draw.text((101 * SCALE, 526 * SCALE), "PAPER 26.1.2",
          font=font(18 * SCALE, bold=True), fill=(52, 198, 210, 255))
draw.text((101 * SCALE, 552 * SCALE), "BY WHYSHALLOW",
          font=font(15 * SCALE, bold=True), fill=(132, 148, 168, 255))

# Character panel
rounded(draw, (742 * SCALE, 86 * SCALE, 1112 * SCALE, 530 * SCALE),
        28 * SCALE, (13, 21, 35, 220),
        (51, 78, 103, 255), 2 * SCALE)

# Panel top indicator
rounded(draw, (782 * SCALE, 112 * SCALE, 1072 * SCALE, 156 * SCALE),
        20 * SCALE, (26, 40, 61, 255),
        (57, 91, 116, 255), 1 * SCALE)
draw.ellipse((800 * SCALE, 130 * SCALE, 812 * SCALE, 142 * SCALE),
             fill=(82, 209, 158, 255))
draw.text((829 * SCALE, 123 * SCALE), "DISPLAY ONLINE",
          font=font(15 * SCALE, bold=True), fill=(168, 201, 208, 255))

# Character
pixel_person(ImageDraw.Draw(base), 826 * SCALE, 174 * SCALE, 2)

# Nameplate over character
rounded(draw, (805 * SCALE, 238 * SCALE, 1028 * SCALE, 286 * SCALE),
        12 * SCALE, (10, 16, 28, 235),
        (52, 198, 210, 255), 2 * SCALE)
draw.text((832 * SCALE, 248 * SCALE), "Shallow",
          font=font(24 * SCALE, bold=True), fill=(229, 247, 244, 255))

# Download/rescale to final resolution
base = base.resize((W, H), Image.Resampling.LANCZOS)
base.convert("RGB").save("/workspaces/NickCore/NickCore-Modrinth-CurseForge-Banner.png",
                         quality=95)
