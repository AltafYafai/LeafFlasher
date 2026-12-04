package com.sid_imp.leaf.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import com.sid_imp.leaf.R
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class FeatureInfoKey {
    BOOT_SELECTION,
    WIPE_DATA,
    ADVANCED_CUSTOM_PARTITIONS,
    VBMETA_VERITY,
    ADVANCED_REBOOT_AFTER_FLASH,
    ADVANCED_TARGET_SLOT,
    SINGLE_PARTITION,
    EXTRACT_IMG_FROM_ZIP,
    DISABLE_AVB,
    ADB_SIDELOAD,
    COMMAND_RUNNER,
    SET_ACTIVE_SLOT,
    GRAB_LOGS,
    FORMAT_DATA
}

data class FeatureInfoSpec(
    val key: FeatureInfoKey,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    @StringRes val whatItDoesRes: Int,
    @StringRes val whenToUseRes: Int,
    @StringRes val tipRes: Int,
    val isCaution: Boolean = false
)

data class TutorStepSpec(
    val stepNumber: Int,
    @StringRes val badgeRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val tileFocusRes: Int,
    @StringRes val explanationRes: Int,
    @StringRes val proTipRes: Int,
    val icon: ImageVector,
    val isBlueAccent: Boolean = false
)

object FeatureGuideCatalog {

    fun getFeatureInfo(key: FeatureInfoKey): FeatureInfoSpec = when (key) {
        FeatureInfoKey.BOOT_SELECTION -> FeatureInfoSpec(
            key = FeatureInfoKey.BOOT_SELECTION,
            titleRes = R.string.fg_boot_slot_auto_reboot,
            icon = Icons.Default.PowerSettingsNew,
            whatItDoesRes = R.string.fg_phones_with_a_b_have_two_system_sides_slot,
            whenToUseRes = R.string.fg_keep_slot_a_and_restart_phone_system_only,
            tipRes = R.string.fg_not_sure_leave_slot_a_restart_phone_select
        )

        FeatureInfoKey.WIPE_DATA -> FeatureInfoSpec(
            key = FeatureInfoKey.WIPE_DATA,
            titleRes = R.string.fg_erase_old_data_wipe,
            icon = Icons.Default.DeleteSweep,
            whatItDoesRes = R.string.fg_deletes_all_apps_photos_accounts_and_setti,
            whenToUseRes = R.string.fg_pick_yes_clean_flash_when_installing_a_new,
            tipRes = R.string.fg_copy_your_important_photos_somewhere_safe,
            isCaution = true
        )

        FeatureInfoKey.ADVANCED_CUSTOM_PARTITIONS -> FeatureInfoSpec(
            key = FeatureInfoKey.ADVANCED_CUSTOM_PARTITIONS,
            titleRes = R.string.fg_add_or_swap_extra_files,
            icon = Icons.AutoMirrored.Filled.NoteAdd,
            whatItDoesRes = R.string.fg_lets_you_put_in_extra_img_files_like_super,
            whenToUseRes = R.string.fg_pick_yes_if_your_guide_gave_you_super_empt,
            tipRes = R.string.fg_after_adding_a_file_tap_its_green_name_chi
        )

        FeatureInfoKey.VBMETA_VERITY -> FeatureInfoSpec(
            key = FeatureInfoKey.VBMETA_VERITY,
            titleRes = R.string.fg_disable_dm_verity_verification,
            icon = Icons.Default.VerifiedUser,
            whatItDoesRes = R.string.fg_disables_android_s_strict_dm_verity_vbmeta,
            whenToUseRes = R.string.fg_pick_yes_for_port_roms_or_gsis_pick_keep_d,
            tipRes = R.string.fg_many_port_roms_stay_stuck_on_boot_unless_y,
            isCaution = true
        )

        FeatureInfoKey.ADVANCED_REBOOT_AFTER_FLASH -> FeatureInfoSpec(
            key = FeatureInfoKey.ADVANCED_REBOOT_AFTER_FLASH,
            titleRes = R.string.fg_what_happens_after_flashing,
            icon = Icons.Default.PowerSettingsNew,
            whatItDoesRes = R.string.fg_decides_if_the_phone_should_turn_right_bac,
            whenToUseRes = R.string.fg_leave_on_restart_phone_system_for_normal_i,
            tipRes = R.string.fg_recommended_for_almost_every_rom_install
        )

        FeatureInfoKey.ADVANCED_TARGET_SLOT -> FeatureInfoSpec(
            key = FeatureInfoKey.ADVANCED_TARGET_SLOT,
            titleRes = R.string.fg_which_slot_to_flash_a_b,
            icon = Icons.Default.SwapHoriz,
            whatItDoesRes = R.string.fg_picks_whether_the_rom_goes_onto_slot_a_slo,
            whenToUseRes = R.string.fg_leave_on_slot_a_unless_your_rom_guide_asks,
            tipRes = R.string.fg_the_app_switches_your_phone_to_the_chosen
        )

        FeatureInfoKey.SINGLE_PARTITION -> FeatureInfoSpec(
            key = FeatureInfoKey.SINGLE_PARTITION,
            titleRes = R.string.fg_flash_one_file_img,
            icon = Icons.Default.Layers,
            whatItDoesRes = R.string.fg_installs_just_one_img_file_like_boot_img_f,
            whenToUseRes = R.string.fg_use_this_to_root_your_phone_install_a_kern,
            tipRes = R.string.fg_the_app_reads_the_filename_to_guess_the_ri
        )

        FeatureInfoKey.EXTRACT_IMG_FROM_ZIP -> FeatureInfoSpec(
            key = FeatureInfoKey.EXTRACT_IMG_FROM_ZIP,
            titleRes = R.string.fg_extract_1_or_more_img_from_zip,
            icon = Icons.Default.FolderZip,
            whatItDoesRes = R.string.fg_reads_a_rom_zip_both_a_b_payload_bin_and_f,
            whenToUseRes = R.string.fg_use_this_to_grab_stock_boot_img_init_boot,
            tipRes = R.string.fg_tap_the_boot_init_boot_quick_button_inside
        )

        FeatureInfoKey.DISABLE_AVB -> FeatureInfoSpec(
            key = FeatureInfoKey.DISABLE_AVB,
            titleRes = R.string.fg_turn_off_avb_check,
            icon = Icons.Default.Security,
            whatItDoesRes = R.string.fg_stops_vbmeta_img_from_blocking_custom_or_r,
            whenToUseRes = R.string.fg_turn_on_only_if_your_rom_or_root_instructi,
            tipRes = R.string.fg_keep_off_for_normal_stock_vbmeta_files,
            isCaution = true
        )

        FeatureInfoKey.ADB_SIDELOAD -> FeatureInfoSpec(
            key = FeatureInfoKey.ADB_SIDELOAD,
            titleRes = R.string.fg_adb_sideload_recovery_zip,
            icon = Icons.Default.SystemUpdate,
            whatItDoesRes = R.string.fg_sends_a_zip_add_on_like_gapps_magisk_or_an,
            whenToUseRes = R.string.fg_on_the_phone_enter_recovery_apply_update_a,
            tipRes = R.string.fg_wait_until_the_phone_screen_says_waiting_f
        )

        FeatureInfoKey.COMMAND_RUNNER -> FeatureInfoSpec(
            key = FeatureInfoKey.COMMAND_RUNNER,
            titleRes = R.string.ui_command_runner,
            icon = Icons.Default.Terminal,
            whatItDoesRes = R.string.fg_sends_one_typed_command_straight_to_your_c,
            whenToUseRes = R.string.fg_handy_for_checking_phone_info_or_typing_a,
            tipRes = R.string.fg_do_not_type_fastboot_or_adb_first_type_onl
        )

        FeatureInfoKey.SET_ACTIVE_SLOT -> FeatureInfoSpec(
            key = FeatureInfoKey.SET_ACTIVE_SLOT,
            titleRes = R.string.fg_switch_active_slot_a_or_b,
            icon = Icons.Default.SwapHoriz,
            whatItDoesRes = R.string.fg_tells_your_phone_whether_to_start_android,
            whenToUseRes = R.string.fg_use_this_if_one_slot_fails_to_start_after,
            tipRes = R.string.fg_works_only_on_a_b_phones_in_fastboot_mode,
            isCaution = true
        )

        FeatureInfoKey.GRAB_LOGS -> FeatureInfoSpec(
            key = FeatureInfoKey.GRAB_LOGS,
            titleRes = R.string.pc_grab_logs_title,
            icon = Icons.Default.Description,
            whatItDoesRes = R.string.pc_grab_logs_info_body,
            whenToUseRes = R.string.pc_grab_logs_sub,
            tipRes = R.string.pc_grab_logs_info_tip
        )

        FeatureInfoKey.FORMAT_DATA -> FeatureInfoSpec(
            key = FeatureInfoKey.FORMAT_DATA,
            titleRes = R.string.fg_format_data_full_erase,
            icon = Icons.Default.DeleteForever,
            whatItDoesRes = R.string.fg_wipes_all_personal_files_apps_accounts_and,
            whenToUseRes = R.string.fg_use_when_clearing_encryption_or_doing_a_fr,
            tipRes = R.string.fg_runs_immediately_when_tapped_and_cannot_be,
            isCaution = true
        )
    }

    val tutorSteps: List<TutorStepSpec> = listOf(
        TutorStepSpec(
            stepNumber = 1,
            badgeRes = R.string.fg_step_1_of_4,
            titleRes = R.string.fg_connect_your_phone,
            tileFocusRes = R.string.fg_top_status_card,
            explanationRes = R.string.fg_plug_the_other_phone_into_this_phone_using,
            proTipRes = R.string.fg_if_nothing_shows_up_tap_the_refresh_button,
            icon = Icons.Default.Usb
        ),
        TutorStepSpec(
            stepNumber = 2,
            badgeRes = R.string.fg_step_2_of_4,
            titleRes = R.string.fg_pick_rom_answer_4_questions,
            tileFocusRes = R.string.fg_flasher_tab,
            explanationRes = R.string.fg_tap_choose_rom_to_pick_a_zip_or_rom_folder,
            proTipRes = R.string.fg_tap_continue_after_each_choice_nothing_sta,
            icon = Icons.Default.Home
        ),
        TutorStepSpec(
            stepNumber = 3,
            badgeRes = R.string.fg_step_3_of_4,
            titleRes = R.string.fg_one_file_or_sideload,
            tileFocusRes = R.string.fg_partition_sideload,
            explanationRes = R.string.fg_want_to_flash_just_one_file_like_rooted_bo,
            proTipRes = R.string.fg_tap_any_small_i_button_anywhere_in_the_app,
            icon = Icons.Default.SystemUpdate,
            isBlueAccent = true
        ),
        TutorStepSpec(
            stepNumber = 4,
            badgeRes = R.string.fg_step_4_of_4,
            titleRes = R.string.fg_watch_progress_tools,
            tileFocusRes = R.string.fg_tools_tab_leaves_log,
            explanationRes = R.string.fg_while_flashing_runs_everything_unnecessary,
            proTipRes = R.string.fg_tap_the_button_at_the_top_right_anytime_to,
            icon = Icons.Default.Terminal
        )
    )
}
