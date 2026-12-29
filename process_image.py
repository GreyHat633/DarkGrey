import os
from PIL import Image

input_path = r"E:\Java\MinecraftMod\RPGItem\图片1.png"
output_path = r"E:\Java\MinecraftMod\DarkGrey\src\main\resources\assets\dark_grey\textures\items\flamegold_flask.png"

def process_image():
    if not os.path.exists(input_path):
        print(f"File not found: {input_path}")
        return
    
    img = Image.open(input_path)
    print(f"Original size: {img.size}, mode: {img.mode}")
    
    # 转换为 RGBA 以确保透明度
    img = img.convert("RGBA")
    
    bbox = img.getbbox()
    min_x, min_y, max_x, max_y = bbox
    block_w = (max_x - min_x) / 30.0
    block_h = (max_y - min_y) / 30.0

    sprite_32 = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for gy in range(30):
        for gx in range(30):
            sx = int(min_x + (gx + 0.5) * block_w)
            sy = int(min_y + (gy + 0.5) * block_h)
            pixel = img.getpixel((sx, sy))
            sprite_32.putpixel((gx + 1, gy + 1), pixel)

    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    sprite_32.save(output_path, format="PNG")
    print(f"Saved crisp 32x32 sprite to: {output_path}")

if __name__ == "__main__":
    process_image()
