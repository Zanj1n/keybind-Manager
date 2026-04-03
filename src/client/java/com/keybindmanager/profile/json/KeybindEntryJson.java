package com.keybindmanager.profile.json;

import java.util.ArrayList;
import java.util.List;

public class KeybindEntryJson {
	public String action;
	public String key;
	public String type = "keyboard";
	public List<String> modifiers = new ArrayList<>();
	public String behavior = "hold";
	public InputModeJson input_mode;
}
