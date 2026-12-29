import json
import os

meteor_item = {
  "id": "meteor",
  "type": "剑",
  "displayName": {
    "zh_CN": "陨星",
    "en_US": "Meteor"
  },
  "texture": "dark_grey:meteor",
  "durability": 0,
  "damage": 335.0,
  "components": [
    {
      "name": "陨星",
      "params": {
        "baseDamage": 335.0,
        "tapThresholdTicks": 6,
        "maxChargeTicks": 40,
        "minLaunchElevationDeg": 20.0,
        "maxLaunchElevationDeg": 70.0,
        "launchMinSpeed": 1.0,
        "launchMaxSpeed": 3.5,
        "trajectoryPreview": True,
        "trajectoryPreviewMaxTicks": 100,
        "trajectoryRenderSkipNearDistance": 1.0,
        "landingRadius": 5.0,
        "landingDamageMultiplier": 3.0,
        "landingScorchStacks": 1,
        "landingIgniteMultiplier": 1.0,
        "cancelMeteorFallDamage": True,
        "dashDistance": 5.0,
        "dashImpactDamageMultiplier": 0.1,
        "dashIgniteMultiplier": 1.0,
        "dashReboundHorizontal": 0.8,
        "dashReboundVertical": 0.4,
        "dashStepHeight": 1.0,
        "trailWidth": 1.0,
        "trailDurationTicks": 60,
        "trailIntervalTicks": 10,
        "trailDamage": 40.0,
        "trailScorchChance": 0.4,
        "trailScorchStacks": 1,
        "trailIgniteChance": 0.4,
        "trailIgniteMultiplier": 1.0
      }
    }
  ],
  "enchantments": ""
}

target_files = [
    r"E:\Java\MinecraftMod\DarkGrey\src\main\resources\assets\dark_grey\data\rpg_items.json",
    r"E:\Java\MinecraftMod\DarkGrey\src\main\resources\assets\dark_grey\rpg_items.json",
    r"E:\Java\MinecraftMod\RPGItem\rpg_items.json"
]

for file_path in target_files:
    if os.path.exists(file_path):
        with open(file_path, "r", encoding="utf-8") as f:
            data = json.load(f)
        
        # Remove existing meteor if present
        data["items"] = [item for item in data.get("items", []) if item.get("id") != "meteor"]
        data["items"].append(meteor_item)
        
        with open(file_path, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
        print(f"Updated {file_path} successfully with {len(data['items'])} items.")
    else:
        print(f"File not found: {file_path}")
