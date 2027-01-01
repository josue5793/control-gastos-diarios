#!/usr/bin/env python3
"""Genera el icono launcher de Control Gastos Diarios (v1.4).

Fuente: app/icono-fuente.png.b64 — PNG 512x512 (cuadrado azul con moneda
dorada de Josué) guardado en base64 para que el repo lo regenere sin
binarios sueltos. Genera:
  - Legacy:   mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png
              (48/72/96/144/192 px, esquinas redondeadas transparentes)
  - Adaptativo (API 26+): ic_launcher_foreground.png en las mismas
              densidades (108/162/216/324/432 px, moneda dorada centrada
              sobre transparente) + mipmap-anydpi-v26/ic_launcher.xml
              con fondo azul @color/ic_launcher_background.
Uso: python3 herramientas/generar_icono.py   (requiere Pillow)
"""
import base64
import io
import os

from PIL import Image, ImageDraw

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
FOREGROUND = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}


def cargar_fuente():
    with open(os.path.join(RAIZ, "app/icono-fuente.png.b64"), "rb") as f:
        datos = base64.b64decode(f.read())
    return Image.open(io.BytesIO(datos)).convert("RGB")


def legacy(fuente, tam):
    im = fuente.resize((tam, tam), Image.LANCZOS).convert("RGBA")
    mascara = Image.new("L", (tam * 4, tam * 4), 0)
    ImageDraw.Draw(mascara).rounded_rectangle(
        [0, 0, tam * 4 - 1, tam * 4 - 1], radius=int(tam * 4 * 0.145), fill=255)
    im.putalpha(mascara.resize((tam, tam), Image.LANCZOS))
    return im


def moneda(fuente):
    """Recorta la moneda dorada (detectada por color) con máscara circular."""
    px = fuente.load()
    w, h = fuente.size
    xs, ys = [], []
    for y in range(h):
        for x in range(w):
            r, g, b = px[x, y]
            if r > 170 and g > 110 and b < 140:
                xs.append(x)
                ys.append(y)
    x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
    lado = max(x1 - x0, y1 - y0) + 8
    cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
    recorte = fuente.crop((cx - lado // 2, cy - lado // 2,
                           cx - lado // 2 + lado, cy - lado // 2 + lado))
    recorte = recorte.convert("RGBA")
    mascara = Image.new("L", (lado * 4, lado * 4), 0)
    ImageDraw.Draw(mascara).ellipse([0, 0, lado * 4 - 1, lado * 4 - 1], fill=255)
    recorte.putalpha(mascara.resize((lado, lado), Image.LANCZOS))
    return recorte


def foreground(mon, tam):
    lienzo = Image.new("RGBA", (tam, tam), (0, 0, 0, 0))
    diametro = int(tam * 0.72)  # dentro de la zona segura adaptativa
    m = mon.resize((diametro, diametro), Image.LANCZOS)
    lienzo.alpha_composite(m, ((tam - diametro) // 2, (tam - diametro) // 2))
    return lienzo


def main():
    fuente = cargar_fuente()
    mon = moneda(fuente)
    for densidad, tam in LEGACY.items():
        carpeta = os.path.join(RAIZ, "app/res", "mipmap-" + densidad)
        os.makedirs(carpeta, exist_ok=True)
        legacy(fuente, tam).save(os.path.join(carpeta, "ic_launcher.png"), optimize=True)
    for densidad, tam in FOREGROUND.items():
        carpeta = os.path.join(RAIZ, "app/res", "mipmap-" + densidad)
        os.makedirs(carpeta, exist_ok=True)
        foreground(mon, tam).save(
            os.path.join(carpeta, "ic_launcher_foreground.png"), optimize=True)
    print("Icono generado: legacy 48-192 px + foreground adaptativo 108-432 px")


if __name__ == "__main__":
    main()
