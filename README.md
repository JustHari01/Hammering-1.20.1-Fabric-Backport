# Hammering for Fabric 1.20.1

Craft iron, gold or diamond hammers. Upgrade a diamond hammer with a netherite upgrade template and a netherite block. Hammering I, II and III mine a 3x3 face one, two or three blocks deep. Sneak for single-block mining. Additional blocks must be suitable for the hammer and no harder than the first.

## Installation

Use Java 17+, Fabric Loader 0.16.14+ and Fabric API 0.92.2 on the client and server. This version uses Fabric directly and does not require Architectury.

## Backport

This port replaces tool components and data-driven enchantments with 1.20.1 item and enchantment APIs. The enchanting table uses 1.20.1 uncommon rarity rather than the custom 1.21 weight. Extra mining uses the server player break path after the first block is broken. The outline predicts candidate blocks and cannot know about every server restriction.

## Building

Use JDK 21 with Gradle 8.14.3. Run gradle clean build. For headless checks run gradle -b check.gradle clean runClient. Run gradle -b server.gradle clean runServer only in a disposable instance after accepting the Minecraft EULA. The test places and mines a stone volume at 20,200,20. Always clean before packaging.

The server probe checks four tiers and recipes, enchantment eligibility, all six orientations and a simulated survival break with a Fabric cancellation and an obsidian exclusion. The headless client check loads the renderer. In-game outlines and third-party claims plugins remain unverified.

## Credits

Unofficial backport by JustHari01 of [Hammering by Command17](https://github.com/Command17/Hammering/tree/de90d4387e9da1a5a934b0b3ec2085a712d12c02), under MIT.
