execute if score #built champions matches 1 run return 0
execute as @p[nbt={OnGround:1b}] at @s align xyz positioned ~ ~ ~80 run function champions:build_all
schedule function champions:check 100t
