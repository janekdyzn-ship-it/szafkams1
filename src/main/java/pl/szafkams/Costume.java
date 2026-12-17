package pl.szafkams;

import org.bukkit.Material;

import java.util.List;

/** Definicja kostiumu wczytana z config.yml. */
public record Costume(String id, String name, Material material, List<String> lore) {
}
