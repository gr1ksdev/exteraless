package tw.nekomimi.nekogram.settings;

import static org.telegram.messenger.LocaleController.getString;
import static org.telegram.ui.LaunchActivity.getLastFragment;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.radolyn.ayugram.utils.AyuState;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextCheckCell2;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import tw.nekomimi.nekogram.GhostAccountConfig;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.ui.cells.AccountCell;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import xyz.nextalone.nagram.NaConfig;

public class GhostModeActivity extends BaseNekoSettingsActivity {

    private static final int MENU_ACCOUNT_GLOBAL = 1000;
    private static final int MENU_ACCOUNT_BASE = 1001;

    /** Conta editada no selecionador; -1 = configuracoes globais, como no AyuGram. */
    private int editingAccount = -1;
    private final ArrayList<Integer> accounts = new ArrayList<>();
    private ActionBarMenuItem accountItem;
    private BackupImageView accountAvatarView;
    private ImageView globalIconView;

    private int ghostEssentialsHeaderRow;
    private int ghostModeToggleRow;

    private int sendReadMessagePacketsRow;
    private int sendReadStoriesPacketsRow;
    private int sendOnlinePacketsRow;
    private int sendUploadProgressRow;
    private int sendOfflinePacketAfterOnlineRow;
    private int ghostModeNoticeRow;
    private int askBeforeOpeningStoryRow;
    private int markReadAfterSendRow;
    private int markReadAfterSendNoticeRow;

    private int sendWithoutSoundRow;
    private int sendWithoutSoundNoticeRow;
    private int scheduledSendRow;
    private int scheduledSendNoticeRow;
    private int interfaceHeaderRow;
    private int showGhostInDrawerRow;
    private int showGhostModeStatusRow;
    private int bottomDividerRow;
    private boolean ghostModeMenuExpanded;

    @Override
    protected List<CollapsibleGroup> collapsibleGroups() {
        return Collections.singletonList(
                new CollapsibleGroup(() -> ghostModeMenuExpanded, expanded -> ghostModeMenuExpanded = expanded));
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        accounts.clear();
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (UserConfig.getInstance(account).getClientUserId() != 0
                    && UserConfig.getInstance(account).getCurrentUser() != null) {
                accounts.add(account);
            }
        }
        if (editingAccount >= 0 && !accounts.contains(editingAccount)) {
            editingAccount = -1;
        }

        ghostEssentialsHeaderRow = addRow("ghostEssentialsHeader");
        ghostModeToggleRow = addRow("GhostMode");
        if (ghostModeMenuExpanded) {
            sendReadMessagePacketsRow = addRow("DontSendReadMessagePackets");
            sendReadStoriesPacketsRow = addRow("DontReadStoriesPackets");
            sendOnlinePacketsRow = addRow("DontSendOnlinePackets");
            sendUploadProgressRow = addRow("DontSendUploadProgress");
            sendOfflinePacketAfterOnlineRow = addRow("SendOfflinePacketAfterOnline");
            ghostModeNoticeRow = addRow();
        } else {
            sendReadMessagePacketsRow = -1;
            sendReadStoriesPacketsRow = -1;
            sendOnlinePacketsRow = -1;
            sendUploadProgressRow = -1;
            sendOfflinePacketAfterOnlineRow = -1;
            ghostModeNoticeRow = -1;
        }
        askBeforeOpeningStoryRow = addRow(NaConfig.INSTANCE.getAskBeforeOpeningStory().getKey());
        markReadAfterSendRow = addRow("MarkReadAfterSend");
        markReadAfterSendNoticeRow = addRow();
        sendWithoutSoundRow = addRow("SilentMessageByDefault");
        sendWithoutSoundNoticeRow = addRow();
        scheduledSendRow = addRow("GhostScheduledSend");
        scheduledSendNoticeRow = addRow();
        interfaceHeaderRow = addRow("ghostInterfaceHeader");
        showGhostInDrawerRow = addRow("GhostModeInDrawer");
        showGhostModeStatusRow = addRow("GhostModeStatusIndicator");
        bottomDividerRow = addRow();
    }

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        normalizeExclusive(-1);
        for (int account : accounts) {
            normalizeExclusive(account);
        }
        return true;
    }

    @Override
    public ActionBar createActionBar(Context context) {
        ActionBar actionBar = super.createActionBar(context);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_ACCOUNT_GLOBAL) {
                    selectEditingAccount(-1);
                } else if (id >= MENU_ACCOUNT_BASE) {
                    selectEditingAccount(id - MENU_ACCOUNT_BASE);
                }
            }
        });
        return actionBar;
    }

    @Override
    public View createView(Context context) {
        View view = super.createView(context);
        setupAccountSelector(context);
        return view;
    }

    private void selectEditingAccount(int account) {
        editingAccount = account;
        normalizeExclusive(account);
        updateAccountSelector();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    /** Botao de avatar no canto, com popup de contas igual ao AyuGram. */
    private void setupAccountSelector(Context context) {
        accountItem = actionBar.createMenu().addItem(0, 0);
        accountItem.setContentDescription(getString(R.string.GhostGlobalSettings));

        globalIconView = new ImageView(context);
        globalIconView.setImageResource(R.drawable.baseline_group_24);
        globalIconView.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.MULTIPLY));
        globalIconView.setBackground(globalCircle());
        globalIconView.setPadding(AndroidUtilities.dp(7), AndroidUtilities.dp(7), AndroidUtilities.dp(7), AndroidUtilities.dp(7));
        globalIconView.setClickable(false);
        accountItem.addView(globalIconView, LayoutHelper.createFrame(36, 36, Gravity.CENTER));

        accountAvatarView = new BackupImageView(context);
        accountAvatarView.setRoundRadius(AndroidUtilities.dp(18));
        accountAvatarView.setClickable(false);
        accountItem.addView(accountAvatarView, LayoutHelper.createFrame(36, 36, Gravity.CENTER));

        updateAccountSelector();
    }

    private GradientDrawable globalCircle() {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0xFFF5A623);
        return circle;
    }

    private void updateAccountSelector() {
        if (accountItem == null) {
            return;
        }
        boolean global = editingAccount < 0;
        globalIconView.setVisibility(global ? View.VISIBLE : View.GONE);
        accountAvatarView.setVisibility(global ? View.GONE : View.VISIBLE);
        if (!global) {
            AvatarDrawable avatarDrawable = new AvatarDrawable();
            avatarDrawable.setTextSize(AndroidUtilities.dp(12));
            var user = UserConfig.getInstance(editingAccount).getCurrentUser();
            avatarDrawable.setInfo(user);
            accountAvatarView.getImageReceiver().setCurrentAccount(editingAccount);
            accountAvatarView.setForUserOrChat(user, avatarDrawable);
        }

        accountItem.removeAllSubItems();
        int width = AndroidUtilities.dp(280);
        accountItem.addSubItem(MENU_ACCOUNT_GLOBAL, createGlobalRow(), width, AndroidUtilities.dp(64));
        for (int account : accounts) {
            AccountCell cell = new AccountCell(getContext());
            cell.setAccount(account, account == editingAccount, false);
            accountItem.addSubItem(MENU_ACCOUNT_BASE + account, cell, width, AndroidUtilities.dp(56));
        }
    }

    private View createGlobalRow() {
        Context context = getContext();
        FrameLayout row = new FrameLayout(context);

        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.baseline_group_24);
        icon.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.MULTIPLY));
        GradientDrawable circle = globalCircle();
        if (editingAccount < 0) {
            circle.setStroke(AndroidUtilities.dp(2), Theme.getColor(Theme.key_switchTrackChecked));
        }
        icon.setBackground(circle);
        icon.setPadding(AndroidUtilities.dp(7), AndroidUtilities.dp(7), AndroidUtilities.dp(7), AndroidUtilities.dp(7));
        row.addView(icon, LayoutHelper.createFrame(36, 36, Gravity.LEFT | Gravity.CENTER_VERTICAL, 16, 0, 0, 0));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(context);
        title.setText(getString(R.string.GhostGlobalSettings));
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        title.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        TextView subtitle = new TextView(context);
        subtitle.setText(getString(R.string.GhostGlobalSettingsInfo));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        subtitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        row.addView(texts, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.LEFT | Gravity.TOP, 68, 0, 16, 0));
        return row;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
    }

    /**
     * "Ler ao interagir" e "Enviar como agendado" nunca ficam ligados juntos,
     * em nenhuma conta. Quem ja tinha os dois salvos fica com o agendado, que
     * e o comportamento que o AyuGhostUtils ja aplicava na pratica.
     */
    private void normalizeExclusive(int account) {
        if (GhostAccountConfig.bool(account, NekoConfig.markReadAfterSend)
                && GhostAccountConfig.bool(account, NaConfig.INSTANCE.getGhostScheduledSend())) {
            GhostAccountConfig.setBool(account, NekoConfig.markReadAfterSend, false);
            AyuState.setAllowReadPacket(false, -1);
        }
    }

    private void updateGhostViews() {
        var isActive = NekoConfig.isGhostModeActive(editingAccount);

        listAdapter.notifyItemChanged(ghostModeToggleRow, PARTIAL);
        if (sendReadMessagePacketsRow >= 0) {
            listAdapter.notifyItemChanged(sendReadMessagePacketsRow, !isActive);
            listAdapter.notifyItemChanged(sendOnlinePacketsRow, !isActive);
            listAdapter.notifyItemChanged(sendUploadProgressRow, !isActive);
            listAdapter.notifyItemChanged(sendReadStoriesPacketsRow, !isActive);
            listAdapter.notifyItemChanged(sendOfflinePacketAfterOnlineRow, isActive);
        }

        NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
    }


    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == ghostModeToggleRow) {
            ghostModeMenuExpanded ^= true;
            updateRows();
            listAdapter.notifyItemChanged(ghostModeToggleRow, PARTIAL);
            if (ghostModeMenuExpanded) {
                listAdapter.notifyItemRangeInserted(ghostModeToggleRow + 1, 6);
            } else {
                listAdapter.notifyItemRangeRemoved(ghostModeToggleRow + 1, 6);
            }
        } else if (position == sendReadMessagePacketsRow) {
            if (!view.isEnabled()) return;
            GhostAccountConfig.toggle(editingAccount, NekoConfig.sendReadMessagePackets);
            ((CheckBoxCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NekoConfig.sendReadMessagePackets), true);
            AyuState.setAllowReadPacket(false, -1);
            updateGhostViews();
        } else if (position == sendReadStoriesPacketsRow) {
            if (!view.isEnabled()) return;
            GhostAccountConfig.toggle(editingAccount, NekoConfig.sendReadStoriesPackets);
            ((CheckBoxCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NekoConfig.sendReadStoriesPackets), true);
            updateGhostViews();
        } else if (position == sendOnlinePacketsRow) {
            if (!view.isEnabled()) return;
            GhostAccountConfig.toggle(editingAccount, NekoConfig.sendOnlinePackets);
            ((CheckBoxCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NekoConfig.sendOnlinePackets), true);
            updateGhostViews();
        } else if (position == sendUploadProgressRow) {
            if (!view.isEnabled()) return;
            GhostAccountConfig.toggle(editingAccount, NekoConfig.sendUploadProgress);
            ((CheckBoxCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NekoConfig.sendUploadProgress), true);
            updateGhostViews();
        } else if (position == sendOfflinePacketAfterOnlineRow) {
            if (!view.isEnabled()) return;
            GhostAccountConfig.toggle(editingAccount, NekoConfig.sendOfflinePacketAfterOnline);
            ((CheckBoxCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NekoConfig.sendOfflinePacketAfterOnline), true);
            updateGhostViews();
        } else if (position == askBeforeOpeningStoryRow) {
            GhostAccountConfig.toggle(editingAccount, NaConfig.INSTANCE.getAskBeforeOpeningStory());
            ((TextCheckCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NaConfig.INSTANCE.getAskBeforeOpeningStory()));
        } else if (position == markReadAfterSendRow) {
            GhostAccountConfig.toggle(editingAccount, NekoConfig.markReadAfterSend);
            ((TextCheckCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NekoConfig.markReadAfterSend));
            AyuState.setAllowReadPacket(false, -1);
            if (GhostAccountConfig.bool(editingAccount, NekoConfig.markReadAfterSend)
                    && GhostAccountConfig.bool(editingAccount, NaConfig.INSTANCE.getGhostScheduledSend())) {
                GhostAccountConfig.setBool(editingAccount, NaConfig.INSTANCE.getGhostScheduledSend(), false);
                listAdapter.notifyItemChanged(scheduledSendRow, PARTIAL);
            }
        } else if (position == sendWithoutSoundRow) {
            NaConfig.INSTANCE.getSilentMessageByDefault().toggleConfigBool();
            ((TextCheckCell) view).setChecked(NaConfig.INSTANCE.getSilentMessageByDefault().Bool());
        } else if (position == scheduledSendRow) {
            GhostAccountConfig.toggle(editingAccount, NaConfig.INSTANCE.getGhostScheduledSend());
            ((TextCheckCell) view).setChecked(GhostAccountConfig.bool(editingAccount, NaConfig.INSTANCE.getGhostScheduledSend()));
            if (GhostAccountConfig.bool(editingAccount, NaConfig.INSTANCE.getGhostScheduledSend())
                    && GhostAccountConfig.bool(editingAccount, NekoConfig.markReadAfterSend)) {
                GhostAccountConfig.setBool(editingAccount, NekoConfig.markReadAfterSend, false);
                AyuState.setAllowReadPacket(false, -1);
                listAdapter.notifyItemChanged(markReadAfterSendRow, PARTIAL);
            }
        } else if (position == showGhostInDrawerRow) {
            NekoConfig.showGhostInDrawer.toggleConfigBool();
            ((TextCheckCell) view).setChecked(NekoConfig.showGhostInDrawer.Bool());
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
        } else if (position == showGhostModeStatusRow) {
            NekoConfig.showGhostModeStatus.toggleConfigBool();
            ((TextCheckCell) view).setChecked(NekoConfig.showGhostModeStatus.Bool());
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
        }
    }

    @Override
    protected boolean onItemLongClick(View view, int position, float x, float y) {
        ConfigItem targetItem = null;
        ConfigItem lockedItem = null;

        if (position == sendReadMessagePacketsRow) {
            targetItem = NekoConfig.sendReadMessagePackets;
            lockedItem = NekoConfig.sendReadMessagePacketsLocked;
        } else if (position == sendReadStoriesPacketsRow) {
            targetItem = NekoConfig.sendReadStoriesPackets;
            lockedItem = NekoConfig.sendReadStoriesPacketsLocked;
        } else if (position == sendOnlinePacketsRow) {
            targetItem = NekoConfig.sendOnlinePackets;
            lockedItem = NekoConfig.sendOnlinePacketsLocked;
        } else if (position == sendUploadProgressRow) {
            targetItem = NekoConfig.sendUploadProgress;
            lockedItem = NekoConfig.sendUploadProgressLocked;
        } else if (position == sendOfflinePacketAfterOnlineRow) {
            targetItem = NekoConfig.sendOfflinePacketAfterOnline;
            lockedItem = NekoConfig.sendOfflinePacketAfterOnlineLocked;
        }

        if (lockedItem != null && targetItem != null) {
            boolean currentLocked = GhostAccountConfig.bool(editingAccount, lockedItem);
            if (!currentLocked && getGhostModeLockedCount() >= 4) {
                AndroidUtilities.shakeViewSpring(view, -4);
                return true;
            }
            GhostAccountConfig.setBool(editingAccount, lockedItem, !currentLocked);
            view.setEnabled(currentLocked);
            listAdapter.notifyItemChanged(ghostModeToggleRow, PARTIAL);
            return true;
        }
        return super.onItemLongClick(view, position, x, y);
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.GhostMode);
    }

    @Override
    public int getSearchGuid() {
        return 35000;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.ayu_ghost;
    }

    @Override
    public String getSearchPrefix() {
        return null;
    }

    @Override
    protected String getKey() {
        return "ghost";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    private int getGhostModeSelectedCount() {
        int count = 0;
        if (!GhostAccountConfig.bool(editingAccount, NekoConfig.sendReadMessagePackets)) count++;
        if (!GhostAccountConfig.bool(editingAccount, NekoConfig.sendReadStoriesPackets)) count++;
        if (!GhostAccountConfig.bool(editingAccount, NekoConfig.sendOnlinePackets)) count++;
        if (!GhostAccountConfig.bool(editingAccount, NekoConfig.sendUploadProgress)) count++;
        if (GhostAccountConfig.bool(editingAccount, NekoConfig.sendOfflinePacketAfterOnline)) count++;
        return count;
    }

    private int getGhostModeLockedCount() {
        int count = 0;
        if (GhostAccountConfig.bool(editingAccount, NekoConfig.sendReadMessagePacketsLocked)) count++;
        if (GhostAccountConfig.bool(editingAccount, NekoConfig.sendReadStoriesPacketsLocked)) count++;
        if (GhostAccountConfig.bool(editingAccount, NekoConfig.sendOnlinePacketsLocked)) count++;
        if (GhostAccountConfig.bool(editingAccount, NekoConfig.sendUploadProgressLocked)) count++;
        if (GhostAccountConfig.bool(editingAccount, NekoConfig.sendOfflinePacketAfterOnlineLocked)) count++;
        return count;
    }

    private class ListAdapter extends BaseListAdapter {

        public ListAdapter(Context context) {
            super(context);
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            if (type == TYPE_CHECKBOX2) {
                return holder.itemView.isEnabled();
            }
            return type == TYPE_CHECK || type == TYPE_CHECK2;
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, boolean payload) {
            switch (holder.getItemViewType()) {
                case TYPE_SHADOW:
                    holder.itemView.setBackground(Theme.getThemedDrawable(mContext,
                            position == bottomDividerRow ? R.drawable.greydivider_bottom : R.drawable.greydivider,
                            Theme.key_windowBackgroundGrayShadow));
                    break;
                case TYPE_CHECK:
                    TextCheckCell textCheckCell = (TextCheckCell) holder.itemView;
                    textCheckCell.setEnabled(true, null);
                    if (position == askBeforeOpeningStoryRow) {
                        textCheckCell.setTextAndValueAndCheck(
                                getString(R.string.AskBeforeOpeningStory),
                                getString(R.string.AskBeforeOpeningStoryInfo),
                                GhostAccountConfig.bool(editingAccount, NaConfig.INSTANCE.getAskBeforeOpeningStory()), true, true);
                    } else if (position == markReadAfterSendRow) {
                        textCheckCell.setTextAndCheck(getString(R.string.MarkReadAfterSend), GhostAccountConfig.bool(editingAccount, NekoConfig.markReadAfterSend), false);
                    } else if (position == sendWithoutSoundRow) {
                        textCheckCell.setTextAndCheck(getString(R.string.SilentMessageByDefault), NaConfig.INSTANCE.getSilentMessageByDefault().Bool(), false);
                    } else if (position == scheduledSendRow) {
                        textCheckCell.setTextAndCheck(getString(R.string.GhostScheduledSend), GhostAccountConfig.bool(editingAccount, NaConfig.INSTANCE.getGhostScheduledSend()), false);
                    } else if (position == showGhostInDrawerRow) {
                        textCheckCell.setTextAndCheck(getString(R.string.GhostModeInDrawer), NekoConfig.showGhostInDrawer.Bool(), true);
                    } else if (position == showGhostModeStatusRow) {
                        textCheckCell.setTextAndCheck(getString(R.string.GhostModeStatusIndicator), NekoConfig.showGhostModeStatus.Bool(), false);
                    }
                    break;
                case TYPE_HEADER:
                    HeaderCell headerCell = (HeaderCell) holder.itemView;
                    if (position == ghostEssentialsHeaderRow) {
                        headerCell.setText(getString(R.string.GhostEssentialsHeader));
                    } else if (position == interfaceHeaderRow) {
                        headerCell.setText(getString(R.string.OEGhostInterfaceHeader));
                    }
                    break;
                case TYPE_INFO_PRIVACY:
                    TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                    cell.setBackground(Theme.getThemedDrawable(mContext, R.drawable.greydivider, Theme.key_windowBackgroundGrayShadow));
                    if (position == ghostModeNoticeRow) {
                        cell.setText(getString(R.string.GhostModeNotice));
                    } else if (position == markReadAfterSendNoticeRow) {
                        cell.setText(getString(R.string.MarkReadAfterSendNotice));
                    } else if (position == scheduledSendNoticeRow) {
                        cell.setText(getString(R.string.GhostScheduledSendNotice));
                    }
                    break;
                case TYPE_CHECK2:
                    TextCheckCell2 checkCell = (TextCheckCell2) holder.itemView;
                    if (position == ghostModeToggleRow) {
                        int selectedCount = getGhostModeSelectedCount();
                        boolean isActive = NekoConfig.isGhostModeActive(editingAccount);
                        checkCell.setTextAndCheck(getString(R.string.GhostMode), isActive, true, true);
                        checkCell.setCollapseArrow(String.format(Locale.US, "%d/5", selectedCount), !ghostModeMenuExpanded, () -> {
                            NekoConfig.toggleGhostMode(editingAccount);
                            String msg = NekoConfig.isGhostModeActive(editingAccount)
                                    ? getString(R.string.GhostModeEnabled)
                                    : getString(R.string.GhostModeDisabled);
                            BulletinFactory.of(getLastFragment()).createSuccessBulletin(msg).show();
                            updateGhostViews();
                        });
                    }
                    checkCell.getCheckBox().setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
                    checkCell.getCheckBox().setDrawIconType(0);
                    break;
                case TYPE_CHECKBOX2:
                    CheckBoxCell checkBoxCell = (CheckBoxCell) holder.itemView;
                    ConfigItem item = null;
                    ConfigItem lockedItem = null;
                    boolean checkValue = false;
                    String title = "";

                    if (position == sendReadMessagePacketsRow) {
                        item = NekoConfig.sendReadMessagePackets;
                        lockedItem = NekoConfig.sendReadMessagePacketsLocked;
                        checkValue = !GhostAccountConfig.bool(editingAccount, item);
                        title = getString(R.string.DontSendReadMessagePackets);
                    } else if (position == sendReadStoriesPacketsRow) {
                        item = NekoConfig.sendReadStoriesPackets;
                        lockedItem = NekoConfig.sendReadStoriesPacketsLocked;
                        checkValue = !GhostAccountConfig.bool(editingAccount, item);
                        title = getString(R.string.DontReadStoriesPackets);
                    } else if (position == sendOnlinePacketsRow) {
                        item = NekoConfig.sendOnlinePackets;
                        lockedItem = NekoConfig.sendOnlinePacketsLocked;
                        checkValue = !GhostAccountConfig.bool(editingAccount, item);
                        title = getString(R.string.DontSendOnlinePackets);
                    } else if (position == sendUploadProgressRow) {
                        item = NekoConfig.sendUploadProgress;
                        lockedItem = NekoConfig.sendUploadProgressLocked;
                        checkValue = !GhostAccountConfig.bool(editingAccount, item);
                        title = getString(R.string.DontSendUploadProgress);
                    } else if (position == sendOfflinePacketAfterOnlineRow) {
                        item = NekoConfig.sendOfflinePacketAfterOnline;
                        lockedItem = NekoConfig.sendOfflinePacketAfterOnlineLocked;
                        checkValue = GhostAccountConfig.bool(editingAccount, item);
                        title = getString(R.string.SendOfflinePacketAfterOnline);
                    }

                    if (item != null && lockedItem != null) {
                        boolean isLocked = GhostAccountConfig.bool(editingAccount, lockedItem);
                        checkBoxCell.setText(title, "", checkValue, position != sendOfflinePacketAfterOnlineRow, true);
                        checkBoxCell.setEnabled(!isLocked);
                    }
                    checkBoxCell.setPad(1);
                    break;
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == ghostEssentialsHeaderRow || position == interfaceHeaderRow) {
                return TYPE_HEADER;
            } else if (position == sendWithoutSoundNoticeRow || position == bottomDividerRow) {
                return TYPE_SHADOW;
            } else if (position == ghostModeNoticeRow || position == markReadAfterSendNoticeRow || position == scheduledSendNoticeRow) {
                return TYPE_INFO_PRIVACY;
            } else if (position == ghostModeToggleRow) {
                return TYPE_CHECK2;
            } else if (sendReadMessagePacketsRow >= 0 && position >= sendReadMessagePacketsRow && position <= sendOfflinePacketAfterOnlineRow) {
                return TYPE_CHECKBOX2;
            }
            return TYPE_CHECK;
        }
    }
}
