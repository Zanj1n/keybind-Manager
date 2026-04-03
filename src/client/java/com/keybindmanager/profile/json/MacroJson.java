package com.keybindmanager.profile.json;

import java.util.ArrayList;
import java.util.List;

public class MacroJson {
	public String id;
	public String name;
	public String key;
	public String behavior = "hold";
	public List<MacroStepJson> steps = new ArrayList<>();
	public boolean interrupt_on_move = true;
	public boolean interrupt_on_damage = true;
}
