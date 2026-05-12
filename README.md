## Getting Started

Welcome to the VS Code Java world. Here is a guideline to help you get started to write Java code in Visual Studio Code.

## AI Shooter Challenge

This project now contains a Java Swing airplane shooting game based on the PDF assignment.

### How to run

1. Open a terminal in the project root.
2. Compile the source:

	```bash
	javac -encoding UTF-8 -d bin src/HelloWorldSwing.java
	```

3. Run the game:

	```bash
	java -cp bin HelloWorldSwing
	```

### Controls

- Move with `WASD` or the arrow keys.
- Shoot with `SPACE`.
- Pause with `P`.
- Restart with `R`.

### Implemented features

- Swing game window with a space-themed UI.
- Player movement and shooting.
- BFS enemy pathfinding on a grid map.
- Obstacles that block movement.
- Score, HP, and level tracking.
- Pause, game over, and restart flow.

## Folder Structure

The workspace contains two folders by default, where:

- `src`: the folder to maintain sources
- `lib`: the folder to maintain dependencies

Meanwhile, the compiled output files will be generated in the `bin` folder by default.

> If you want to customize the folder structure, open `.vscode/settings.json` and update the related settings there.

## Dependency Management

The `JAVA PROJECTS` view allows you to manage your dependencies. More details can be found [here](https://github.com/microsoft/vscode-java-dependency#manage-dependencies).
