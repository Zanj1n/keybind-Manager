package com.keybindmanager.profile.json;

import java.util.ArrayList;
import java.util.List;

public class ProfileJson {
	public String id;
	public String name;
	public int priority;
	public ProfileConditionsJson conditions;
	public List<KeybindEntryJson> keybinds = new ArrayList<>();
}
