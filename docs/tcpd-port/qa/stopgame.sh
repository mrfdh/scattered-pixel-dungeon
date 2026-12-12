#!/bin/bash
for p in $(pgrep -f "Implementation-Title=io.mrfdh"); do kill $p; done
for p in $(pgrep -f "wrapper.jar desktop:debug"); do kill $p; done
