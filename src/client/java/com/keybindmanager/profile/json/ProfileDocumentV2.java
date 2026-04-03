package com.keybindmanager.profile.json;

import java.util.ArrayList;
import java.util.List;

/**
 * Root JSON document (schema version 2.0) for import/export.
 */
public class ProfileDocumentV2 {
	public String version;
	public String minecraft_version;
	public List<ProfileJson> profiles = new ArrayList<>();
	public List<MacroJson> macros = new ArrayList<>();
}
