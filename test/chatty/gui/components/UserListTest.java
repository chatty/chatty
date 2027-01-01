
package chatty.gui.components;

import chatty.Room;
import chatty.User;
import chatty.util.settings.Settings;
import java.util.Arrays;
import java.util.Collections;
import javax.swing.SwingUtilities;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class UserListTest {
    
    private final User a = new User("a", Room.EMPTY);
    private final User b = new User("b", Room.EMPTY);
    private final User c = new User("c", Room.EMPTY);
    private final User d = new User("d", Room.EMPTY);
    private final User e = new User("e", Room.EMPTY);
    
    private static UserList createUserList() {
        Settings settings = new Settings("", null);
        settings.addBoolean("displayColoredNamesInUserlist", false);
        return new UserList(null, null, settings);
    }
    
    @Test
    public void testSelectionWhenAddingUsers() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            UserList list = createUserList();
            list.addUser(a);
            list.addUser(c);
            list.addUser(e);
            list.setSelectedValue(c, false);
            
            // Directly before and after selected
            list.addUser(b);
            assertEquals(Collections.singletonList(c), list.getSelectedValuesList());
            list.addUser(d);
            assertEquals(Collections.singletonList(c), list.getSelectedValuesList());
            assertEquals(c, list.getModel().getElementAt(list.getAnchorSelectionIndex()));
            assertEquals(c, list.getModel().getElementAt(list.getLeadSelectionIndex()));
            
            // Update (remove/add) user directly before selected
            list.updateUser(b);
            assertEquals(Collections.singletonList(c), list.getSelectedValuesList());
        });
    }
    
    @Test
    public void testMultipleSelectionWhenAddingUsers() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            UserList list = createUserList();
            list.addUser(a);
            list.addUser(b);
            list.addUser(d);
            list.setSelectionInterval(1, 2);
            
            // Inserted between two selected
            list.addUser(c);
            assertEquals(Arrays.asList(b, d), list.getSelectedValuesList());
            
            // Inserted at the end, not affecting selection
            list.addUser(e);
            assertEquals(Arrays.asList(b, d), list.getSelectedValuesList());
        });
    }
    
}
