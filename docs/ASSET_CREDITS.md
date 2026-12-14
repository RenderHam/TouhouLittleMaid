# Asset credits

## Maid skins (MVP)

The four 64×64 skins in `assets/touhou_little_maid/textures/entity/maid/` (`nazrin`,
`tewi_inaba`, `kazami_yuka`, `saigyouji_yuyuko`) are **generated for this rewrite** in the
vanilla `HumanoidModel` UV layout. They are not copies of the original mod's textures.

The original mod's same-named files are Bedrock-model texture atlases, not humanoid-layout skins.
They were evaluated in Phase 2 and **rendered as incoherent patches** on `HumanoidModel` (the
runtime UV check failed). Faithful rendering of those atlases belongs to the P8 Bedrock/GeckoLib
pipeline, where the model JSON supplies the UV mapping. Source for reference only:
`reference/src/main/resources/assets/touhou_little_maid/tlm_custom_pack/touhou_little_maid-1.0.0/assets/touhou_little_maid/textures/entity/`
(upstream Touhou Little Maid by tartaricacid, CC BY-NC-SA); no files from it are shipped here.
