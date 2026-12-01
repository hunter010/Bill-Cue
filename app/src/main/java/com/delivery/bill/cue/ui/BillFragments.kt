package com.delivery.bill.cue.ui

import android.os.Bundle
import android.view.*
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.delivery.bill.cue.MainActivity

abstract class BillFragment : Fragment() {
    protected abstract val page: String
    private val model: BillViewModel by activityViewModels()
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { BillTheme { BillScreen(page, model, requireActivity() as MainActivity) } }
        }
    override fun onResume() { super.onResume(); model.refreshReminders() }
}
class OverviewFragment : BillFragment() {
    override val page: String get() = requireArguments().getString("page", "home")
    companion object { fun newInstance(page: String) = OverviewFragment().apply { arguments = Bundle().apply { putString("page", page) } } }
}
class SettingsFragment : BillFragment() { override val page = "settings" }
class EditorFragment : BillFragment() { override val page = "editor" }
class DetailFragment : BillFragment() { override val page = "detail" }

class StatisticsFragment : BillFragment() { override val page = "statistics" }

class NotificationsFragment : BillFragment() { override val page = "notifications" }

class LibraryFragment : Fragment() {
    private val model: BillViewModel by activityViewModels()
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            val pick=requireArguments().getBoolean("pick")
            setContent { BillTheme { LibraryScreen(model,pick,{parentFragmentManager.popBackStack()}) { item->(requireActivity() as MainActivity).useTemplate(item,pick) } } }
        }
    companion object { fun newInstance(pick:Boolean)=LibraryFragment().apply{arguments=Bundle().apply{putBoolean("pick",pick)}} }
}
