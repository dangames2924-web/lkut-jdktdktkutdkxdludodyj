kill @e[tag=champ_hub,distance=..90]
function champions:hub_clear
function champions:hub_shell
function champions:hub_decor
scoreboard players set #built champions 1
tellraw @a {"text":"Centro Pokémon Champions construído!","color":"gold"}
