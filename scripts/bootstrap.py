# SPDX-License-Identifier: MIT
"""Fetch a project-local Java 25 toolchain."""
import hashlib
import json
from pathlib import Path
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
TOOLS = ROOT / '.tools'
TOOLS.mkdir(exist_ok=True)


def download(url, path):
    request = urllib.request.Request(url, headers={'User-Agent': 'SoulCatcherPlus-development'})
    with urllib.request.urlopen(request, timeout=120) as response, path.open('wb') as output:
        while chunk := response.read(1024 * 1024):
            output.write(chunk)


def java():
    if list(TOOLS.glob('jdk-25*/bin/javac.exe')):
        return
    request = urllib.request.Request('https://api.adoptium.net/v3/assets/latest/25/hotspot?architecture=x64&image_type=jdk&os=windows', headers={'User-Agent': 'SoulCatcherPlus-development'})
    with urllib.request.urlopen(request, timeout=60) as response:
        package = json.load(response)[0]['binary']['package']
    archive = TOOLS / 'jdk25.zip'
    download(package['link'], archive)
    if hashlib.sha256(archive.read_bytes()).hexdigest() != package['checksum']:
        raise RuntimeError('Java archive checksum mismatch')
    with zipfile.ZipFile(archive) as source:
        source.extractall(TOOLS)
    print('Project-local Java 25 installed (SHA-256 verified)', flush=True)


if __name__ == "__main__":
    java()
