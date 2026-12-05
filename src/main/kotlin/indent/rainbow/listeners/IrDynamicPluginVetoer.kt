package indent.rainbow.listeners

import com.intellij.ide.plugins.DynamicPluginVetoer
import com.intellij.ide.plugins.IdeaPluginDescriptor

class IrDynamicPluginVetoer : DynamicPluginVetoer {
    override fun vetoPluginUnload(pluginDescriptor: IdeaPluginDescriptor): String? {
        return if (pluginDescriptor.pluginId.idString == "indent-rainbow.indent-rainbow") {
            "Indent Rainbow doesn't support dynamic unload"
        } else {
            null
        }
    }
}