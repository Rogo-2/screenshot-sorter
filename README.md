# \# Screenshot Location

# 

# A lightweight client-side Fabric mod that lets you choose \*\*where your Minecraft screenshots are saved\*\*, with optional automatic subfolders per server or world.

# 

# \## Features

# 

# \- \*\*Custom screenshot folder\*\*: save screenshots anywhere, even on another drive

# \- \*\*Subfolders per server / world\*\*: screenshots are sorted automatically (server address in multiplayer, world name in singleplayer)

# \- \*\*Settings screen\*\* through \[Mod Menu](https://modrinth.com/mod/modmenu), with "Use default" and "Open folder" buttons

# \- \*\*Commands\*\* for quick changes in-game

# \- \*\*Works with other clients\*\*: screenshots saved by clients that use their own screenshot code (tested with Dawn Client) are moved to your folder too

# \- Never overwrites existing screenshots

# 

# \## Commands

# 

# | Command | What it does |

# |---|---|

# | `/screenshotlocation` | Show current settings |

# | `/screenshotlocation set <path>` | Set the screenshot folder, e.g. `D:\\Pictures\\Minecraft` |

# | `/screenshotlocation reset` | Go back to the default `.minecraft/screenshots` folder |

# | `/screenshotlocation subfolders <true\\|false>` | Turn per-server/world subfolders on or off |

# | `/screenshotlocation toggle` | Turn the mod on or off |

# | `/screenshotlocation open` | Get a clickable link to the folder |

# 

# \## Requirements

# 

# \- Minecraft 26.4.1

# \- Fabric Loader

# \- \[Fabric API](https://modrinth.com/mod/fabric-api)

# \- \[Mod Menu](https://modrinth.com/mod/modmenu) (optional, for the settings screen)

# 

# \## Notes

# 

# \- Settings are stored in `config/screenshot-location.json`.

# \- Using a client with its own screenshot features (like Dawn's \*\*\[Open]\*\* button or screenshot gallery)? Those may not find screenshots after they're moved, since they only look in the default folder.

# 

# \## License

# 

# \[MIT](LICENSE) © Rogo

