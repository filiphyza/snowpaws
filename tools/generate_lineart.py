"""
Make new coloring pages with Google Imagen (Vertex AI) and clean them up for Snowpaws.

    pip install -r tools/requirements.txt
    gcloud auth application-default login
    python tools/generate_lineart.py --project YOUR_GCP_PROJECT

Each subject becomes app/src/main/assets/pictures/<id>.png and is added to catalog.json.
Cleanup makes the pictures safe for one-touch-one-area painting:
  * pure black lines on white (no grey shading),
  * lines thickened and small gaps closed, so areas don't leak into each other,
  * areas too small for a child's finger are filled in black.
Look at every picture before shipping it: the model sometimes adds text or odd details.
Keep prompts to original characters (no Disney or other brands).
"""
import argparse
import json
import pathlib

import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

ROOT = pathlib.Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets/pictures"

STYLE = (
    "Children's coloring book page. Clean bold black outlines on a pure white background, "
    "even thick line weight, no shading, no grey, no filled black areas, no text. "
    "Cute cartoon style for a 4 to 7 year old, large simple shapes, a few background details."
)

SUBJECTS = [
    ("kitten_mittens", "Kittens", "kittens", 2, "Two fluffy kittens playing with a pair of knitted mittens"),
    ("princess_sledding", "Sledding Princess", "princess", 3, "A smiling snow princess with a snowflake tiara riding a sled down a snowy hill with her kitten"),
    ("ice_palace_ball", "Ice Palace Ball", "princess", 3, "A princess in a big ball gown dancing in an ice palace hall with snowflake decorations"),
    ("kitten_snow_angel", "Snow Angel Kitty", "kittens", 2, "A happy kitten making a snow angel, snowflakes falling"),
    ("winter_forest", "Winter Forest", "winter", 3, "A cosy winter forest with pine trees, a fox, a rabbit and a little cabin"),
    ("hot_cocoa", "Hot Cocoa Kitty", "kittens", 2, "A kitten in a scarf holding a big mug of hot cocoa with marshmallows"),
]


def generate(project: str, location: str, prompt: str) -> Image.Image:
    import vertexai
    from vertexai.preview.vision_models import ImageGenerationModel

    vertexai.init(project=project, location=location)
    model = ImageGenerationModel.from_pretrained("imagen-3.0-generate-002")
    result = model.generate_images(prompt=prompt, number_of_images=1, aspect_ratio="1:1")
    return result.images[0]._pil_image


def clean(img: Image.Image, size: int = 2048, line_px: int = 3, min_area_frac: float = 1 / 2500) -> Image.Image:
    gray = np.asarray(img.convert("L").resize((size, size), Image.LANCZOS))
    line = gray < 140
    line = ndimage.binary_closing(line, structure=np.ones((5, 5)))          # close small gaps
    line = ndimage.binary_dilation(line, iterations=line_px)                 # bolder outlines
    labels, n = ndimage.label(~line)
    areas = ndimage.sum(np.ones_like(labels), labels, index=np.arange(1, n + 1))
    tiny = np.isin(labels, np.nonzero(areas < size * size * min_area_frac)[0] + 1)
    line |= tiny                                                             # specks become outline
    out = np.where(line, 30, 255).astype(np.uint8)
    return Image.fromarray(out, "L").filter(ImageFilter.SMOOTH)



def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--project", required=True)
    ap.add_argument("--location", default="us-central1")
    ap.add_argument("--only", help="generate just this subject id")
    args = ap.parse_args()

    catalog_path = ASSETS / "catalog.json"
    catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
    known = {p["id"] for p in catalog["pictures"]}

    for pid, name, category, level, subject in SUBJECTS:
        if args.only and pid != args.only:
            continue
        print(f"Generating {pid}...")
        raw = generate(args.project, args.location, f"{subject}. {STYLE}")
        clean(raw).save(ASSETS / f"{pid}.png", optimize=True)
        if pid not in known:
            catalog["pictures"].append(
                {"id": pid, "name": name, "category": category, "level": level, "file": f"pictures/{pid}.png", "isNew": True}
            )
    catalog_path.write_text(json.dumps(catalog, indent=1, ensure_ascii=False), encoding="utf-8")
    print("Done. Review the new pictures before building.")


if __name__ == "__main__":
    main()
