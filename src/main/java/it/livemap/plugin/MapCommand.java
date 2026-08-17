package it.livemap.plugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class MapCommand implements CommandExecutor {

    private final LiveMapPlugin plugin;

    public MapCommand(LiveMapPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String url = plugin.getWebsiteUrl();
        if (url == null || url.isEmpty()) {
            sender.sendMessage(Component.text("La mappa non e' ancora configurata su questo server."));
            return true;
        }

        Component message = Component.text("[clicca qui per aprire la mappa]")
                .color(NamedTextColor.AQUA)
                .decorate(TextDecoration.UNDERLINED)
                .clickEvent(ClickEvent.openUrl(url));

        sender.sendMessage(message);
        return true;
    }
}
