
package chatty.gui.components;

import chatty.AccountManager;
import chatty.gui.GuiUtil;
import chatty.lang.Language;
import chatty.util.StringUtil;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.util.Set;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

/**
 * Shows the additional accounts and allows adding/removing them.
 */
public class AccountsDialog extends JDialog {

    public interface Listener {

        /**
         * Start getting login data for a new account.
         */
        void addAccount();

        /**
         * Remove the given account.
         *
         * @param username The account name
         * @param revoke Whether to revoke the token as well
         */
        void removeAccount(String username, boolean revoke);
    }

    private final AccountManager accounts;
    private final Listener listener;
    private final DefaultListModel<AccountManager.Account> model = new DefaultListModel<>();
    private final JList<AccountManager.Account> list = new JList<>(model);
    private final JButton removeButton = new JButton(Language.getString("dialog.button.remove"));
    private final JLabel mainAccountLabel = new JLabel();

    public AccountsDialog(Window owner, AccountManager accounts, Listener listener) {
        super(owner);
        this.accounts = accounts;
        this.listener = listener;
        setTitle(Language.getString("accounts.title"));
        setLayout(new GridBagLayout());

        GridBagConstraints gbc;

        gbc = GuiUtil.makeGbc(0, 0, 3, 1);
        add(new JLabel("<html><body style='width:320px;'>"+Language.getString("accounts.info")), gbc);

        gbc = GuiUtil.makeGbc(0, 1, 3, 1, GridBagConstraints.WEST);
        add(mainAccountLabel, gbc);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(6);
        list.setCellRenderer((JList<? extends AccountManager.Account> l, AccountManager.Account value, int index, boolean isSelected, boolean cellHasFocus) -> {
            JLabel label = new JLabel();
            Set<String> channels = accounts.getChannels(value.username);
            String text = value.username;
            if (!channels.isEmpty()) {
                text += "  ("+StringUtil.join(channels, ", ")+")";
            }
            label.setText(text);
            label.setOpaque(true);
            label.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 4, 2, 4));
            if (isSelected) {
                label.setBackground(l.getSelectionBackground());
                label.setForeground(l.getSelectionForeground());
            }
            else {
                label.setBackground(l.getBackground());
                label.setForeground(l.getForeground());
            }
            return label;
        });
        list.addListSelectionListener(e -> updateButtons());

        gbc = GuiUtil.makeGbc(0, 2, 3, 1);
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1;
        gbc.weighty = 1;
        add(new JScrollPane(list), gbc);

        JButton addButton = new JButton(Language.getString("accounts.button.add"));
        addButton.addActionListener(e -> listener.addAccount());
        gbc = GuiUtil.makeGbc(0, 3, 1, 1, GridBagConstraints.WEST);
        add(addButton, gbc);

        removeButton.addActionListener(e -> removeSelected());
        gbc = GuiUtil.makeGbc(1, 3, 1, 1, GridBagConstraints.WEST);
        gbc.weightx = 1;
        add(removeButton, gbc);

        JButton closeButton = new JButton(Language.getString("dialog.button.close"));
        closeButton.addActionListener(e -> setVisible(false));
        gbc = GuiUtil.makeGbc(2, 3, 1, 1, GridBagConstraints.EAST);
        add(closeButton, gbc);

        GuiUtil.installEscapeCloseOperation(this);
        update((String) null);
        pack();
        setMinimumSize(getPreferredSize());
    }

    /**
     * Update the list of accounts.
     *
     * @param mainAccount The name of the main account (may be null or empty)
     */
    public final void update(String mainAccount) {
        AccountManager.Account selected = list.getSelectedValue();
        model.clear();
        for (AccountManager.Account account : accounts.getAccounts()) {
            model.addElement(account);
            if (selected != null && selected.username.equals(account.username)) {
                list.setSelectedIndex(model.size() - 1);
            }
        }
        if (mainAccount != null) {
            mainAccountLabel.setText(Language.getString("accounts.mainAccount",
                    mainAccount.isEmpty() ? "-" : mainAccount));
        }
        updateButtons();
    }

    private void updateButtons() {
        removeButton.setEnabled(list.getSelectedValue() != null);
    }

    private void removeSelected() {
        AccountManager.Account account = list.getSelectedValue();
        if (account == null) {
            return;
        }
        String[] options = new String[]{
            Language.getString("login.removeLogin.button.revoke"),
            Language.getString("login.removeLogin.button.remove"),
            Language.getString("dialog.button.cancel")};
        int result = JOptionPane.showOptionDialog(this,
                "<html><body style='width:300px;'>"
                        + Language.getString("accounts.remove.info", account.username),
                Language.getString("login.removeLogin.title"),
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);
        if (result == 0 || result == 1) {
            listener.removeAccount(account.username, result == 0);
        }
    }

}
