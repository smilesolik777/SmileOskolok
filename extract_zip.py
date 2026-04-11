import zipfile
import os

with zipfile.ZipFile('DiamondWorld.zip', 'r') as zip_ref:
    for member in zip_ref.namelist():
        try:
            zip_ref.extract(member, 'resourcepack')
        except:
            # Пропускаем проблемные файлы
            print(f"Skipped: {member}")
            continue

print("Extraction completed!")
