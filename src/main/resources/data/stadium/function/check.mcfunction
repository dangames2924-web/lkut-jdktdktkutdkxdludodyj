execute if score #built stadium matches 1 run return 0
execute as @p[nbt={OnGround:1b}] at @s align xyz run function stadium:build_all
schedule function stadium:check 40t
